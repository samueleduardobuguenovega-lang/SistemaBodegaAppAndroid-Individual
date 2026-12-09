package com.android.sistemabodegaappandroid.nube;

import com.android.sistemabodegaappandroid.model.Producto;

import java.util.Locale;

/**
 * Los datos de un producto del inventario local ya formateados como los escribe
 * el usuario en el formulario de Firebase.
 *
 * <p>Es la costura entre las dos partes de la app: el inventario guarda números
 * y una categoría por id; el formulario de la nube escribe texto. Acá se hace
 * esa traducción en una función sin efectos, para probarla sin Android.
 */
public class DatosFormulario {

    private final String nombre;
    private final String categoria;
    private final String precio;
    private final String stock;

    public DatosFormulario(String nombre, String categoria, String precio, String stock) {
        this.nombre = nombre == null ? "" : nombre;
        this.categoria = categoria == null ? "" : categoria;
        this.precio = precio == null ? "" : precio;
        this.stock = stock == null ? "" : stock;
    }

    /** Traduce un producto del inventario a lo que se ve en el formulario. */
    public static DatosFormulario desde(Producto producto, String nombreCategoria) {
        if (producto == null) {
            return new DatosFormulario("", "", "", "");
        }
        return new DatosFormulario(
                producto.getNombre(),
                nombreCategoria,
                precioComoTexto(producto.getPrecioVenta()),
                String.valueOf(producto.getStockActual()));
    }

    /**
     * Precio sin decimales cuando es entero (1990, no 1990.0): es como se
     * escribe a mano y como lo valida {@link PanelNube}.
     */
    static String precioComoTexto(double precio) {
        if (precio == Math.rint(precio)) {
            return String.valueOf((long) precio);
        }
        return String.format(Locale.getDefault(), "%.2f", precio);
    }

    public String getNombre() {
        return nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getPrecio() {
        return precio;
    }

    public String getStock() {
        return stock;
    }

    /** Línea que se muestra en el selector: nombre y stock, para no elegir a ciegas. */
    public String etiqueta() {
        return nombre + " · stock " + stock;
    }
}
