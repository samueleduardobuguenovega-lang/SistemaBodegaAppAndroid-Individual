package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.android.sistemabodegaappandroid.nube.PanelNube;
import com.android.sistemabodegaappandroid.nube.ProductoNube;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reglas del formulario que alimenta la base de datos externa (Unidad III).
 *
 * <p>Se prueban sin red ni Android porque son decisiones de la app: qué se
 * puede enviar a Firebase, cómo se lee un precio escrito por el usuario y cómo
 * se convierte en producto lo que devuelve el servidor.
 */
public class NubeValidacionTest {

    /** Un producto sin nombre no viaja a Firebase: la app avisa y no envía. */
    @Test
    public void sinNombreNoSePuedeEnviar() {
        assertEquals("Escribe el nombre del producto",
                PanelNube.validarProducto("   ", "1990", "5"));
        assertEquals("Escribe el nombre del producto",
                PanelNube.validarProducto(null, "1990", "5"));
    }

    /** Sin precio tampoco: el nodo tendría un dato vacío. */
    @Test
    public void sinPrecioNoSePuedeEnviar() {
        assertEquals("Escribe el precio del producto",
                PanelNube.validarProducto("Arroz", "", "5"));
    }

    /** El precio tiene que ser un número. */
    @Test
    public void precioNoNumericoSeRechaza() {
        assertNotNull(PanelNube.validarProducto("Arroz", "mil pesos", "5"));
    }

    /** El stock vacío cuenta como cero; con texto, se rechaza. */
    @Test
    public void elStockAceptaVacioPeroNoTexto() {
        assertNull(PanelNube.validarProducto("Arroz", "1990", ""));
        assertNotNull(PanelNube.validarProducto("Arroz", "1990", "cinco"));
    }

    /** Se acepta el precio con o sin separador de miles chileno. */
    @Test
    public void elPrecioAceptaMilesYDecimales() {
        assertEquals(1990d, PanelNube.precioDe("1990"), 0.001);
        assertEquals(1990d, PanelNube.precioDe("1.990"), 0.001);
        assertEquals(12500d, PanelNube.precioDe("$ 12.500"), 0.001);
        assertEquals(1990.5d, PanelNube.precioDe("1990,50"), 0.001);
    }

    /** El stock llega como entero, sin decimales. */
    @Test
    public void elStockSeConvierteAEntero() {
        assertEquals(12, PanelNube.stockDe("12"));
        assertEquals(0, PanelNube.stockDe(""));
    }

    /** El mapa que se escribe en Firebase lleva los campos del requerimiento. */
    @Test
    public void elProductoSeEscribeConSusCampos() {
        ProductoNube producto = new ProductoNube("Arroz grado 1", "Abarrotes", 1990, 8,
                1730000000000L, "samuel");
        Map<String, Object> mapa = producto.aMapa();

        assertEquals("Arroz grado 1", mapa.get("nombre"));
        assertEquals("Abarrotes", mapa.get("categoria"));
        assertEquals(1990d, (Double) mapa.get("precio"), 0.001);
        assertEquals(8, mapa.get("stock"));
        assertEquals("samuel", mapa.get("autor"));
        assertEquals(ProductoNube.ORIGEN, mapa.get("origen"));
    }

    /** Lo que llega del servidor se reconstruye aunque los números vengan como Long. */
    @Test
    public void laLecturaToleraNumerosDelServidor() {
        Map<String, Object> nodo = new HashMap<>();
        nodo.put("nombre", "Leche");
        nodo.put("categoria", "Lácteos");
        nodo.put("precio", 990L);
        nodo.put("stock", 3L);
        nodo.put("enviadoEn", 1730000000000L);

        ProductoNube producto = ProductoNube.desdeMapa(nodo);
        assertEquals("Leche", producto.getNombre());
        assertEquals(990d, producto.getPrecio(), 0.001);
        assertEquals(3, producto.getStock());
    }

    /** La lista muestra primero lo último enviado y salta los nodos incompletos. */
    @Test
    public void laListaOrdenaPorEnvioYDescartaLoQueNoEsProducto() {
        Map<String, Object> nodos = new HashMap<>();
        nodos.put("a", mapa("Arroz", 1000L, 1500L));
        nodos.put("b", mapa("Fideos", 1000L, 1200L));
        nodos.put("c", "valor suelto escrito a mano");

        List<ProductoNube> productos = ProductoNube.desdeNodos(nodos);

        assertEquals(2, productos.size());
        assertEquals("Arroz", productos.get(0).getNombre());
        assertEquals("Fideos", productos.get(1).getNombre());
    }

    /** La línea de apoyo dice categoría, precio y stock: se entiende sin abrir nada. */
    @Test
    public void elDetalleMuestraCategoriaPrecioYStock() {
        ProductoNube producto = new ProductoNube("Arroz", "Abarrotes", 1990, 4, 0, "");
        assertEquals("Abarrotes · $1.990 · stock 4", producto.detalle());

        ProductoNube sinCategoria = new ProductoNube("Arroz", "", 1990, 4, 0, "");
        assertEquals("Sin categoría · $1.990 · stock 4", sinCategoria.detalle());
    }

    private static Map<String, Object> mapa(String nombre, long precio, long enviadoEn) {
        Map<String, Object> nodo = new HashMap<>();
        nodo.put("nombre", nombre);
        nodo.put("categoria", "Abarrotes");
        nodo.put("precio", precio);
        nodo.put("stock", 1L);
        nodo.put("enviadoEn", enviadoEn);
        return nodo;
    }
}
