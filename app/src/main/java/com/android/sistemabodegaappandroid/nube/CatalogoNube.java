package com.android.sistemabodegaappandroid.nube;

import java.util.List;

/**
 * Lo que la pantalla necesita de la base de datos externa, sin saber que es
 * Firebase.
 *
 * <p>La interfaz existe para poder probar el formulario y la lista sin red: en
 * las pruebas se reemplaza por una implementación en memoria. En producción la
 * única implementación es {@link CatalogoFirebase}.
 */
public interface CatalogoNube {

    /** Envía un producto al nodo del catálogo. */
    void guardar(ProductoNube producto, Respuesta respuesta);

    /** Lee una vez el catálogo completo. */
    void listar(Lista lista);

    /** Respuesta del envío: o guardó, o falló con un motivo legible. */
    interface Respuesta {
        void alGuardar(String nombre);

        void alFallar(String motivo);
    }

    /** Respuesta de la lectura del catálogo. */
    interface Lista {
        void alLlegar(List<ProductoNube> productos);

        void alFallar(String motivo);
    }
}
