package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.view.ContextThemeWrapper;

import com.android.sistemabodegaappandroid.db.DatabaseHelper;
import com.android.sistemabodegaappandroid.db.PanelDao;
import com.android.sistemabodegaappandroid.db.ProductoDao;
import com.android.sistemabodegaappandroid.model.BarraGrafico;
import com.android.sistemabodegaappandroid.model.PanelResumen;
import com.android.sistemabodegaappandroid.model.PeriodoPanel;
import com.android.sistemabodegaappandroid.model.Producto;
import com.android.sistemabodegaappandroid.model.TipoMovimiento;
import com.android.sistemabodegaappandroid.ui.GraficoBarras;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Centro de control: periodos, agregados y graficos.
 *
 * <p>Lo que se prueba es la lectura que el dueno necesita: que vendio, que no,
 * por categoria y en que ventana de tiempo. Corre contra SQLite de verdad
 * porque la mitad del trabajo son las cinco consultas agregadas del
 * {@link PanelDao}, y un mock no dice nada de un GROUP BY.</p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w390dp-h844dp-xhdpi")
public class PanelGraficosTest {

    private DatabaseHelper helper;
    private PanelDao panelDao;
    private int idAbarrotes;
    private int idLimpieza;
    private int idArroz;
    private int idFideos;
    private int idDetergente;
    private int idSinVentas;

    // Reloj real: los movimientos sembrados son relativos a hoy, así que las
    // ventanas tienen que medirse contra el mismo "ahora".
    private static final long AHORA = System.currentTimeMillis();

    @Before
    public void setUp() {
        helper = new DatabaseHelper(RuntimeEnvironment.getApplication());
        ProductoDao productoDao = new ProductoDao(helper);
        panelDao = new PanelDao(helper);

        idAbarrotes = (int) helper.insertCategoria("Abarrotes", "prueba");
        idLimpieza = (int) helper.insertCategoria("Limpieza", "prueba");

        idArroz = (int) productoDao.insertarProductoConStockInicial(
                producto("SKU-ARROZ", "Arroz 1kg", idAbarrotes, 1000, 20), 20, "admin", 0);
        idFideos = (int) productoDao.insertarProductoConStockInicial(
                producto("SKU-FIDEOS", "Fideos 400g", idAbarrotes, 2000, 20), 20, "admin", 0);
        idDetergente = (int) productoDao.insertarProductoConStockInicial(
                producto("SKU-DETERGENTE", "Detergente 1L", idLimpieza, 3000, 20), 20, "admin", 0);
        idSinVentas = (int) productoDao.insertarProductoConStockInicial(
                producto("SKU-QUIETO", "Salsa de soya", idAbarrotes, 1500, 8), 8, "admin", 0);

        // Ventas dentro del mes, una venta vieja que no debe contar y una venta
        // de la otra categoria para probar el filtro.
        sembrarMovimiento(idArroz, TipoMovimiento.SALIDA, 5, 2);
        sembrarMovimiento(idFideos, TipoMovimiento.SALIDA, 2, 1);
        sembrarMovimiento(idArroz, TipoMovimiento.SALIDA, 30, 400);
        sembrarMovimiento(idDetergente, TipoMovimiento.SALIDA, 4, 3);
    }

    @Test
    public void elTopVendeSoloLoDelPeriodoYOrdenado() {
        PanelResumen mes = panelDao.cargar(PeriodoPanel.MES, 0, AHORA);

        assertEquals("entran las tres salidas de los ultimos 30 dias", 3,
                mes.getMasVendidos().size());
        BarraGrafico primero = mes.getMasVendidos().get(0);
        assertEquals("el arroz es el mas vendido del mes", "Arroz 1kg", primero.getEtiqueta());
        assertEquals("la venta de hace 400 dias no cuenta", 5.0, primero.getValor(), 0.001);
        assertEquals("detergente quedo segundo con 4 unidades", "Detergente 1L",
                mes.getMasVendidos().get(1).getEtiqueta());
        assertEquals("el tercero es fideos", "Fideos 400g",
                mes.getMasVendidos().get(2).getEtiqueta());

        PanelResumen hoy = panelDao.cargar(PeriodoPanel.HOY, 0, AHORA);
        assertEquals("las ventas fueron ayer y anteayer: hoy no hay nada", 0,
                hoy.getMasVendidos().size());
        assertTrue("sin salidas el periodo queda marcado como vacio",
                hoy.isSinVentasEnElPeriodo());
    }

    @Test
    public void elResumenSumaMontoYUnidadesDelPeriodo() {
        PanelResumen mes = panelDao.cargar(PeriodoPanel.MES, 0, AHORA);

        assertEquals("5 arroz + 2 fideos + 4 detergente", 11, mes.getUnidadesVendidas());
        assertEquals("5*1000 + 2*2000 + 4*3000", 21000, mes.getMontoVendido());
        assertEquals("los cuatro productos estan activos", 4, mes.getProductosActivos());
        assertTrue("hay productos en el catalogo", mes.getValorInventario() > 0);
    }

    @Test
    public void loQueNoSeVendeEsElQueTieneStockYSalidasCero() {
        PanelResumen mes = panelDao.cargar(PeriodoPanel.MES, 0, AHORA);

        boolean encontrado = false;
        for (BarraGrafico barra : mes.getSinVentas()) {
            assertFalse("un producto que vendio no puede aparecer en «no se vende»",
                    "Arroz 1kg".equals(barra.getEtiqueta()));
            if ("Salsa de soya".equals(barra.getEtiqueta())) {
                encontrado = true;
                assertEquals("muestra el stock que esta quieto", 8.0, barra.getValor(), 0.001);
            }
        }
        assertTrue("la salsa sin ventas tiene que aparecer", encontrado);
        assertEquals("el que si vendio no aparece", 1, mes.getSinVentas().size());
    }

    @Test
    public void elFiltroDeCategoriaAcotaTodoElPanel() {
        PanelResumen abarrotes = panelDao.cargar(PeriodoPanel.MES, idAbarrotes, AHORA);

        assertEquals("solo arroz y fideos", 7, abarrotes.getUnidadesVendidas());
        assertEquals("5*1000 + 2*2000", 9000, abarrotes.getMontoVendido());
        assertEquals("una sola categoria en el grafico", 1, abarrotes.getPorCategoria().size());
        assertEquals("Abarrotes", abarrotes.getPorCategoria().get(0).getEtiqueta());
        assertEquals("solo los 3 productos de abarrotes", 3, abarrotes.getProductosActivos());

        PanelResumen limpieza = panelDao.cargar(PeriodoPanel.MES, idLimpieza, AHORA);
        assertEquals("el detergente es la otra categoria", 4, limpieza.getUnidadesVendidas());
        assertEquals("3000 * 4", 12000, limpieza.getMontoVendido());
    }

    @Test
    public void lasVentanasDicenCuantosDiasCubren() {
        assertEquals(1, PeriodoPanel.HOY.getDias());
        assertEquals(7, PeriodoPanel.SEMANA.getDias());
        assertEquals(30, PeriodoPanel.MES.getDias());
        assertEquals(180, PeriodoPanel.SEMESTRE.getDias());
        assertEquals(365, PeriodoPanel.ANIO.getDias());
        assertEquals("Mes", PeriodoPanel.MES.getEtiqueta());
    }

    @Test
    public void elPeriodoArrancaALasCeroDelPrimerDia() {
        for (PeriodoPanel periodo : PeriodoPanel.values()) {
            String desde = periodo.desde(AHORA);
            assertTrue("formato canonico para comparar con MOVIMIENTO.fecha: " + desde,
                    desde.matches("\\d{4}-\\d{2}-\\d{2} 00:00:00"));
        }

        Calendar esperado = Calendar.getInstance();
        esperado.setTimeInMillis(AHORA);
        esperado.add(Calendar.DAY_OF_YEAR, -29);
        String mes = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(esperado.getTime());
        assertEquals("Mes son 30 dias contando hoy", mes + " 00:00:00",
                PeriodoPanel.MES.desde(AHORA));
    }

    @Test
    public void laPantallaTieneLosGraficosYElSelectorDePeriodo() {
        Context contexto = new ContextThemeWrapper(RuntimeEnvironment.getApplication(),
                R.style.Theme_SistemaBodegaAppAndroid);
        View raiz = LayoutInflater.from(contexto)
                .inflate(R.layout.activity_informes, null, false);

        assertNotNull("el contenedor del centro de control", raiz.findViewById(R.id.containerPanel));
        assertNotNull("el selector de periodo", raiz.findViewById(R.id.chipsPeriodo));
        int[] chips = {R.id.chipHoy, R.id.chipSemana, R.id.chipMes,
                R.id.chipSemestre, R.id.chipAnio};
        for (int id : chips) {
            assertNotNull("falta un chip de periodo", raiz.findViewById(id));
        }
        assertNotNull(raiz.findViewById(R.id.spinnerCategoriaPanel));

        GraficoBarras masVendidos = raiz.findViewById(R.id.graficoMasVendidos);
        assertNotNull("grafico de lo que mas se vende", masVendidos);
        assertNotNull("grafico de lo que no se vende", raiz.findViewById(R.id.graficoSinVentas));
        assertNotNull("grafico por categoria", raiz.findViewById(R.id.graficoCategorias));
        assertNotNull("el resumen de montos", raiz.findViewById(R.id.tvPanelVendido));

        assertEquals("arranca oculto: se ve al elegir la pestaña",
                View.GONE, raiz.findViewById(R.id.containerPanel).getVisibility());
    }

    @Test
    public void elGraficoDibujaUnaFilaPorBarraYResisteElVacio() {
        GraficoBarras grafico = new GraficoBarras(RuntimeEnvironment.getApplication());
        GraficoBarras vacio = new GraficoBarras(RuntimeEnvironment.getApplication());
        assertEquals("sin datos no hay barras", 0, vacio.getCantidadBarras());

        grafico.setBarras(java.util.Arrays.asList(
                new BarraGrafico("Arroz", 5, "5 u"),
                new BarraGrafico("Fideos", 2, "2 u")));
        assertEquals(2, grafico.getCantidadBarras());

        grafico.measure(View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        assertEquals("dos filas de 46dp a xhdpi", 2 * 46 * 2,
                grafico.getMeasuredHeight());
    }

    // --- helpers ---

    private Producto producto(String sku, String nombre, int idCategoria,
                              double precioVenta, int stock) {
        Producto p = new Producto();
        p.setSkuCodigo(sku);
        p.setNombre(nombre);
        p.setPrecioCosto(precioVenta * 0.7);
        p.setPrecioVenta(precioVenta);
        p.setStockMinimo(5);
        p.setIdCategoria(idCategoria);
        p.setUnidadMedida("UNIDAD");
        p.setActivo(1);
        return p;
    }

    /** Inserta un movimiento con fecha propia: el DAO siempre estampa "ahora". */
    private void sembrarMovimiento(int idProducto, TipoMovimiento tipo, int cantidad,
                                   int diasAtras) {
        Calendar calendario = Calendar.getInstance();
        calendario.add(Calendar.DAY_OF_YEAR, -diasAtras);
        String fecha = new SimpleDateFormat(PeriodoPanel.FORMATO_FECHA, Locale.US)
                .format(new Date(calendario.getTimeInMillis()));

        ContentValues valores = new ContentValues();
        valores.put("id_producto", idProducto);
        valores.put("tipo", tipo.getValor());
        valores.put("cantidad", cantidad);
        valores.put("usuario", "admin");
        valores.put("fecha", fecha);
        helper.getWritableDatabase().insert("MOVIMIENTO", null, valores);
    }
}
