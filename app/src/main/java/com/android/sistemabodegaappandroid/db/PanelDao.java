package com.android.sistemabodegaappandroid.db;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.android.sistemabodegaappandroid.model.BarraGrafico;
import com.android.sistemabodegaappandroid.model.PanelResumen;
import com.android.sistemabodegaappandroid.model.PeriodoPanel;
import com.android.sistemabodegaappandroid.util.FormatoMoneda;

/**
 * Consultas agregadas del centro de control.
 *
 * <p>Todo se resuelve con cinco consultas a la base local y no con recorridos
 * en Java: la base ya sabe agrupar, y traer todos los movimientos del año al
 * telefono para contarlos en memoria es justo lo que hacia lenta la pantalla.
 * Las salidas son las ventas; las entradas quedan como referencia de reposicion.</p>
 */
public class PanelDao {

    private static final String SIN_CATEGORIA = "Sin categoría";

    private final DatabaseHelper helper;

    public PanelDao(DatabaseHelper helper) {
        this.helper = helper;
    }

    /**
     * Arma el resumen completo del periodo.
     *
     * @param periodo     ventana de tiempo
     * @param idCategoria filtro de categoria, 0 o menos para todas
     * @param ahora       instante de referencia (se inyecta para poder probar)
     */
    public PanelResumen cargar(PeriodoPanel periodo, int idCategoria, long ahora) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String desde = periodo.desde(ahora);
        String filtroCategoria = idCategoria > 0 ? " AND p.id_categoria = ?" : "";

        PanelResumen resumen = new PanelResumen();
        cargarMovimientos(db, desde, idCategoria, filtroCategoria, resumen);
        cargarInventario(db, idCategoria, resumen);
        cargarMasVendidos(db, desde, idCategoria, filtroCategoria, resumen);
        cargarPorCategoria(db, desde, idCategoria, filtroCategoria, resumen);
        cargarSinVentas(db, desde, idCategoria, filtroCategoria, resumen);
        return resumen;
    }

    /** Unidades y monto del periodo, separando salidas de entradas. */
    private void cargarMovimientos(SQLiteDatabase db, String desde, int idCategoria,
                                   String filtroCategoria, PanelResumen resumen) {
        String sql = "SELECT"
                + " COALESCE(SUM(CASE WHEN m.tipo = 'SALIDA' THEN m.cantidad ELSE 0 END), 0) AS vendidas,"
                + " COALESCE(SUM(CASE WHEN m.tipo = 'SALIDA' THEN m.cantidad * p.precio_venta ELSE 0 END), 0) AS monto,"
                + " COALESCE(SUM(CASE WHEN m.tipo = 'ENTRADA' THEN m.cantidad ELSE 0 END), 0) AS entradas"
                + " FROM " + DatabaseHelper.TABLE_MOVIMIENTO + " m"
                + " JOIN " + DatabaseHelper.TABLE_PRODUCTO + " p ON p.id_producto = m.id_producto"
                + " WHERE m.fecha >= ?" + filtroCategoria;

        try (Cursor c = db.rawQuery(sql, argumentos(desde, idCategoria))) {
            if (c.moveToFirst()) {
                resumen.setUnidadesVendidas(c.getLong(0));
                resumen.setMontoVendido(Math.round(c.getDouble(1)));
                resumen.setUnidadesEntradas(c.getLong(2));
            }
        }
    }

    /** Tamano del catalogo, cuantos estan bajo el minimo y cuanto vale el stock. */
    private void cargarInventario(SQLiteDatabase db, int idCategoria, PanelResumen resumen) {
        String sql = "SELECT COUNT(*) AS activos,"
                + " COALESCE(SUM(CASE WHEN stock_actual <= stock_minimo THEN 1 ELSE 0 END), 0) AS bajos,"
                + " COALESCE(SUM(stock_actual * precio_costo), 0) AS valor"
                + " FROM " + DatabaseHelper.TABLE_PRODUCTO
                + " WHERE activo = 1" + (idCategoria > 0 ? " AND id_categoria = ?" : "");

        try (Cursor c = db.rawQuery(sql, argumentos(null, idCategoria))) {
            if (c.moveToFirst()) {
                resumen.setProductosActivos(c.getInt(0));
                resumen.setProductosStockBajo(c.getInt(1));
                resumen.setValorInventario(Math.round(c.getDouble(2)));
            }
        }
    }

    /** Top de productos por unidades vendidas en el periodo. */
    private void cargarMasVendidos(SQLiteDatabase db, String desde, int idCategoria,
                                   String filtroCategoria, PanelResumen resumen) {
        String sql = "SELECT p.nombre AS nombre, SUM(m.cantidad) AS unidades,"
                + " SUM(m.cantidad * p.precio_venta) AS monto"
                + " FROM " + DatabaseHelper.TABLE_MOVIMIENTO + " m"
                + " JOIN " + DatabaseHelper.TABLE_PRODUCTO + " p ON p.id_producto = m.id_producto"
                + " WHERE m.tipo = 'SALIDA' AND m.fecha >= ?" + filtroCategoria
                + " GROUP BY m.id_producto"
                + " ORDER BY unidades DESC, monto DESC"
                + " LIMIT 5";

        try (Cursor c = db.rawQuery(sql, argumentos(desde, idCategoria))) {
            while (c.moveToNext()) {
                resumen.getMasVendidos().add(new BarraGrafico(
                        c.getString(0),
                        c.getDouble(1),
                        c.getLong(1) + " u · " + FormatoMoneda.pesos(c.getDouble(2))));
            }
        }
    }

    /** Ventas por categoria: que familia de productos mueve la bodega. */
    private void cargarPorCategoria(SQLiteDatabase db, String desde, int idCategoria,
                                    String filtroCategoria, PanelResumen resumen) {
        String sql = "SELECT c.nombre_categoria AS nombre, SUM(m.cantidad) AS unidades,"
                + " SUM(m.cantidad * p.precio_venta) AS monto"
                + " FROM " + DatabaseHelper.TABLE_MOVIMIENTO + " m"
                + " JOIN " + DatabaseHelper.TABLE_PRODUCTO + " p ON p.id_producto = m.id_producto"
                + " LEFT JOIN " + DatabaseHelper.TABLE_CATEGORIA + " c ON c.id_categoria = p.id_categoria"
                + " WHERE m.tipo = 'SALIDA' AND m.fecha >= ?" + filtroCategoria
                + " GROUP BY p.id_categoria"
                + " ORDER BY unidades DESC"
                + " LIMIT 6";

        try (Cursor c = db.rawQuery(sql, argumentos(desde, idCategoria))) {
            while (c.moveToNext()) {
                String nombre = c.isNull(0) ? SIN_CATEGORIA : c.getString(0);
                resumen.getPorCategoria().add(new BarraGrafico(
                        nombre,
                        c.getDouble(1),
                        c.getLong(1) + " u · " + FormatoMoneda.pesos(c.getDouble(2))));
            }
        }
    }

    /**
     * Productos con stock que no vendieron nada en el periodo.
     *
     * Se ordena por stock: es lo que esta ocupando plata en la bodega sin
     * moverse, que es la pregunta real detras de «que no se vende».
     */
    private void cargarSinVentas(SQLiteDatabase db, String desde, int idCategoria,
                                 String filtroCategoria, PanelResumen resumen) {
        String sql = "SELECT p.nombre AS nombre, p.stock_actual AS stock"
                + " FROM " + DatabaseHelper.TABLE_PRODUCTO + " p"
                + " WHERE p.activo = 1 AND p.stock_actual > 0" + filtroCategoria
                + " AND NOT EXISTS (SELECT 1 FROM " + DatabaseHelper.TABLE_MOVIMIENTO + " m"
                + "  WHERE m.id_producto = p.id_producto AND m.tipo = 'SALIDA' AND m.fecha >= ?)"
                + " ORDER BY p.stock_actual DESC"
                + " LIMIT 5";

        try (Cursor c = db.rawQuery(sql, argumentos(desde, idCategoria))) {
            while (c.moveToNext()) {
                int stock = c.getInt(1);
                resumen.getSinVentas().add(new BarraGrafico(
                        c.getString(0),
                        stock,
                        stock + " en stock"));
            }
        }
    }

    /** Argumentos en el mismo orden en que aparecen los comodines. */
    private String[] argumentos(String desde, int idCategoria) {
        if (desde == null) {
            return idCategoria > 0 ? new String[]{String.valueOf(idCategoria)} : new String[]{};
        }
        if (idCategoria > 0) {
            return new String[]{desde, String.valueOf(idCategoria)};
        }
        return new String[]{desde};
    }
}
