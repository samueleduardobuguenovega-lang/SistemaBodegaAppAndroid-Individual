package com.android.sistemabodegaappandroid.nube;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * Catálogo en Firebase Realtime Database.
 *
 * <p>Escribe con {@code push()} para que cada envío sea un nodo nuevo con clave
 * propia (dos productos con el mismo nombre no se pisan) y lee el nodo completo
 * una sola vez con {@code addListenerForSingleValueEvent}: la pantalla muestra
 * la foto del catálogo, no un flujo continuo que se quede abierto.
 *
 * <p>Si el proyecto no trae su {@code google-services.json}, Firebase no tiene
 * configuración y {@code FirebaseDatabase.getInstance()} lanza al pedir la
 * referencia. En vez de dejar que la app se caiga, se responde con el motivo: el
 * mensaje es el que guía a agregar el archivo y recompilar.
 */
public class CatalogoFirebase implements CatalogoNube {

    private static final String FALTA_CONFIGURACION =
            "Firebase sin configurar: falta google-services.json en app/";

    @Override
    public void guardar(ProductoNube producto, Respuesta respuesta) {
        DatabaseReference referencia;
        try {
            referencia = referencia();
        } catch (IllegalStateException error) {
            respuesta.alFallar(FALTA_CONFIGURACION);
            return;
        }

        referencia.push().setValue(producto.aMapa())
                .addOnCompleteListener(tarea -> {
                    if (tarea.isSuccessful()) {
                        respuesta.alGuardar(producto.getNombre());
                    } else {
                        respuesta.alFallar(motivo(tarea.getException()));
                    }
                });
    }

    @Override
    public void listar(Lista lista) {
        DatabaseReference referencia;
        try {
            referencia = referencia();
        } catch (IllegalStateException error) {
            lista.alFallar(FALTA_CONFIGURACION);
            return;
        }

        referencia.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Object valor = snapshot.getValue();
                if (valor instanceof java.util.Map) {
                    @SuppressWarnings("unchecked")
                    java.util.Map<String, Object> nodos = (java.util.Map<String, Object>) valor;
                    List<ProductoNube> productos = ProductoNube.desdeNodos(nodos);
                    lista.alLlegar(productos);
                } else {
                    lista.alLlegar(new java.util.ArrayList<>());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                lista.alFallar(error.getMessage());
            }
        });
    }

    /**
     * Nodo del catálogo; falla si el proyecto no tiene configuración de
     * Firebase. {@code getInstance()} es el que lanza cuando la app no tiene
     * {@code google-services.json}: se traduce a un mensaje entendible.
     */
    private DatabaseReference referencia() {
        try {
            return FirebaseDatabase.getInstance().getReference(ConfiguracionNube.RUTA_CATALOGO);
        } catch (IllegalStateException error) {
            throw new IllegalStateException(FALTA_CONFIGURACION, error);
        }
    }

    private static String motivo(Exception error) {
        if (error == null || error.getMessage() == null || error.getMessage().isEmpty()) {
            return "Firebase rechazó el envío";
        }
        return error.getMessage();
    }
}
