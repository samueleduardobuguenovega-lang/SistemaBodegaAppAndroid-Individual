package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.android.sistemabodegaappandroid.model.Producto;
import com.android.sistemabodegaappandroid.nube.DatosFormulario;
import com.android.sistemabodegaappandroid.nube.PanelNube;

import org.junit.Test;

/**
 * El lazo con el inventario local: un producto de la app se convierte en lo que
 * se ve escrito en el formulario de Firebase.
 *
 * <p>Importa que el precio quede como lo escribe una persona y que lo que se
 * completa pase la validación sin correcciones a mano.
 */
public class DatosFormularioTest {

    private Producto producto(String nombre, double precioVenta, int stock, int idCategoria) {
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setPrecioVenta(precioVenta);
        p.setStockActual(stock);
        p.setIdCategoria(idCategoria);
        return p;
    }

    /** Nombre, categoría, precio y stock llegan tal cual al formulario. */
    @Test
    public void elProductoSeTraduceAlFormulario() {
        DatosFormulario datos = DatosFormulario.desde(
                producto("Arroz grado 1", 1250, 7, 3), "Abarrotes");

        assertEquals("Arroz grado 1", datos.getNombre());
        assertEquals("Abarrotes", datos.getCategoria());
        assertEquals("1250", datos.getPrecio());
        assertEquals("7", datos.getStock());
        assertEquals("Arroz grado 1 · stock 7", datos.etiqueta());
    }

    /** Un precio entero se escribe sin ".0": 1990, no 1990.0. */
    @Test
    public void elPrecioEnteroNoLlevaDecimales() {
        assertEquals("1990", DatosFormulario.desde(producto("Arroz", 1990, 1, 1), "x").getPrecio());
    }

    /** Un precio con decimales igual pasa la validación del formulario. */
    @Test
    public void elPrecioConDecimalesSobreviveLaValidacion() {
        DatosFormulario datos = DatosFormulario.desde(producto("Arroz", 1990.5, 1, 1), "x");

        assertNull(PanelNube.validarProducto(datos.getNombre(), datos.getPrecio(), datos.getStock()));
        assertEquals(1990.5, PanelNube.precioDe(datos.getPrecio()), 0.001);
    }

    /** Categoría desconocida no rompe la fila: queda vacía. */
    @Test
    public void sinCategoriaElCampoQuedaVacio() {
        DatosFormulario datos = DatosFormulario.desde(producto("Arroz", 1000, 0, 9), null);

        assertEquals("", datos.getCategoria());
        assertEquals("0", datos.getStock());
        assertNull("sin categoría igual se puede enviar", 
                PanelNube.validarProducto(datos.getNombre(), datos.getPrecio(), datos.getStock()));
    }

    /** Producto nulo (no debería pasar) devuelve campos vacíos y no revienta. */
    @Test
    public void sinProductoDevuelveCamposVacios() {
        DatosFormulario datos = DatosFormulario.desde(null, "Abarrotes");

        assertTrue(datos.getNombre().isEmpty());
        assertTrue(datos.getPrecio().isEmpty());
        assertTrue("sin nombre no se puede enviar",
                PanelNube.validarProducto(datos.getNombre(), "1", "1") != null);
    }
}
