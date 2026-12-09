package com.android.sistemabodegaappandroid.nube;

import com.android.sistemabodegaappandroid.util.FormatoMoneda;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Un producto tal como viaja a Firebase Realtime Database.
 *
 * <p>Es una copia plana del inventario, no la tabla local: la nube guarda lo
 * mínimo para que otro dispositivo pueda leer el catálogo (nombre, categoría,
 * precio, stock) más dos datos de auditoría (quién lo envió y cuándo). El mapa
 * es exactamente lo que Realtime Database escribe en el nodo, y la vuelta
 * convierte lo que llega del servidor —donde los números vuelven como Long o
 * Double según cómo se guardaron— a tipos de la app.
 */
public class ProductoNube {

    /** Marca de origen: distingue lo que sube la app de lo escrito a mano. */
    public static final String ORIGEN = "bodega-mercadito";

    private final String nombre;
    private final String categoria;
    private final double precio;
    private final int stock;
    private final long enviadoEn;
    private final String autor;

    public ProductoNube(String nombre, String categoria, double precio, int stock,
                        long enviadoEn, String autor) {
        this.nombre = nombre == null ? "" : nombre.trim();
        this.categoria = categoria == null ? "" : categoria.trim();
        this.precio = precio;
        this.stock = stock;
        this.enviadoEn = enviadoEn;
        this.autor = autor == null ? "" : autor;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public double getPrecio() {
        return precio;
    }

    public int getStock() {
        return stock;
    }

    public long getEnviadoEn() {
        return enviadoEn;
    }

    public String getAutor() {
        return autor;
    }

    /** Lo que se escribe en Firebase: claves estables y valores simples. */
    public Map<String, Object> aMapa() {
        Map<String, Object> mapa = new HashMap<>();
        mapa.put("nombre", nombre);
        mapa.put("categoria", categoria);
        mapa.put("precio", precio);
        mapa.put("stock", stock);
        mapa.put("enviadoEn", enviadoEn);
        mapa.put("autor", autor);
        mapa.put("origen", ORIGEN);
        return mapa;
    }

    /**
     * Reconstruye un producto desde un nodo de Realtime Database.
     *
     * <p>Un nodo puede venir incompleto (alguien escribió a mano en la consola)
     * o con números en otro tipo; acá se tolera y se completa con cero en vez
     * de romper el listado entero.
     */
    public static ProductoNube desdeMapa(Map<String, ?> mapa) {
        if (mapa == null) {
            return new ProductoNube("", "", 0, 0, 0, "");
        }
        return new ProductoNube(
                texto(mapa.get("nombre")),
                texto(mapa.get("categoria")),
                numero(mapa.get("precio")),
                (int) numero(mapa.get("stock")),
                (long) numero(mapa.get("enviadoEn")),
                texto(mapa.get("autor")));
    }

    /** Convierte un resultado de Firebase (varios nodos) en una lista legible. */
    public static List<ProductoNube> desdeNodos(Map<String, ?> nodos) {
        List<ProductoNube> productos = new ArrayList<>();
        if (nodos == null) {
            return productos;
        }
        for (Object valor : nodos.values()) {
            if (valor instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, ?> mapa = (Map<String, ?>) valor;
                productos.add(desdeMapa(mapa));
            }
        }
        // Lo último enviado primero: es lo que el dueño espera ver.
        Collections.sort(productos, (a, b) -> Long.compare(b.getEnviadoEn(), a.getEnviadoEn()));
        return productos;
    }

    /** Línea de apoyo del listado: categoría, precio y stock en una sola. */
    public String detalle() {
        String marcaCategoria = categoria.isEmpty() ? "Sin categoría" : categoria;
        return marcaCategoria + " · " + FormatoMoneda.pesos(precio) + " · stock " + stock;
    }

    private static String texto(Object valor) {
        return valor == null ? "" : String.valueOf(valor).trim();
    }

    /** Firebase devuelve Long para enteros y Double para decimales. */
    private static double numero(Object valor) {
        if (valor instanceof Number) {
            return ((Number) valor).doubleValue();
        }
        if (valor instanceof String) {
            try {
                return Double.parseDouble(((String) valor).replace(",", "."));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }
}
