package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.sistemabodegaappandroid.nube.MensajeMqtt;
import com.android.sistemabodegaappandroid.nube.ProductoNube;
import com.android.sistemabodegaappandroid.ui.PestanasNube;
import com.android.sistemabodegaappandroid.ui.adapter.MensajeMqttAdapter;
import com.android.sistemabodegaappandroid.ui.adapter.ProductoNubeAdapter;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;

/**
 * Captura la pantalla de la nube para la documentación y comprueba, sobre el
 * layout real, que los controles que pide la evaluación existen y se ven.
 *
 * <p>Mismo criterio que {@link RenderPantallasTest}: se infla el layout con el
 * tema real y datos de ejemplo, sin levantar la Activity (la sesión cifrada no
 * existe en la JVM).
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "w390dp-h844dp-xhdpi")
public class RenderNubeTest {

    private static final File SALIDA = new File("build/screens");

    @Before
    public void preparar() {
        SALIDA.mkdirs();
    }

    /**
     * La pantalla con las dos tarjetas cargadas: producto guardado en Firebase,
     * catálogo leído y mensajes enviados y recibidos por el bróker.
     */
    @Test
    public void pantallaDeNube() {
        View v = inflar(R.layout.activity_nube);

        escribir(v, R.id.etNubeNombre, "Arroz grado 1");
        escribir(v, R.id.etNubeCategoria, "Abarrotes");
        escribir(v, R.id.etNubePrecio, "1990");
        escribir(v, R.id.etNubeStock, "8");
        texto(v, R.id.tvEstadoFirebase, "Guardado en Firebase: Arroz grado 1");

        RecyclerView catalogo = v.findViewById(R.id.rvNubeCatalogo);
        ProductoNubeAdapter adaptadorCatalogo = new ProductoNubeAdapter();
        catalogo.setLayoutManager(new LinearLayoutManager(v.getContext()));
        catalogo.setAdapter(adaptadorCatalogo);
        adaptadorCatalogo.actualizar(Arrays.asList(
                new ProductoNube("Arroz grado 1", "Abarrotes", 1990, 8, 1765000000000L, "samuel"),
                new ProductoNube("Fideos 400 g", "Abarrotes", 1250, 3, 1764900000000L, "samuel")));
        visible(v, R.id.tvNubeCatalogoVacio, View.GONE);

        texto(v, R.id.tvEstadoMqtt, "Conectado a test.mosquitto.org · bodega/mercadito/pedidos");
        escribir(v, R.id.etNubeMensaje, "reponer arroz");

        RecyclerView mensajes = v.findViewById(R.id.rvNubeMensajes);
        MensajeMqttAdapter adaptadorMensajes = new MensajeMqttAdapter();
        mensajes.setLayoutManager(new LinearLayoutManager(v.getContext()));
        mensajes.setAdapter(adaptadorMensajes);
        adaptadorMensajes.actualizar(Arrays.asList(
                new MensajeMqtt("bodega/mercadito/pedidos", "reponer arroz", 1765000060000L, true),
                new MensajeMqtt("bodega/mercadito/pedidos", "reponer arroz", 1765000050000L, false)));
        visible(v, R.id.tvNubeMensajesVacio, View.GONE);
        texto(v, R.id.tvContadorMensajes, "2 mensajes en esta sesión");
        // Conectado: el botón de enviar está habilitado de verdad.
        v.findViewById(R.id.btnNubeEnviar).setEnabled(true);

        // Los dos botones que exige la pauta tienen que estar en la pantalla.
        assertNotNull("falta el botón de envío a Firebase", v.findViewById(R.id.btnNubeGuardar));
        assertNotNull("falta el botón de listar la base", v.findViewById(R.id.btnNubeVerLista));
        assertNotNull("falta el botón de conectar al bróker", v.findViewById(R.id.btnNubeConectar));
        assertNotNull("falta el botón de enviar el mensaje", v.findViewById(R.id.btnNubeEnviar));
        assertNotNull("falta el lazo con el inventario", v.findViewById(R.id.btnNubeDelInventario));

        guardar(v, "10-nube");
    }

    /** La pantalla recién abierta: nada leído todavía. */
    @Test
    public void pantallaDeNubeVacia() {
        View v = inflar(R.layout.activity_nube);
        texto(v, R.id.tvEstadoFirebase, "Escribe el producto y envíalo a Firebase");
        texto(v, R.id.tvEstadoMqtt, "Sin conexión con el bróker");
        guardar(v, "11-nube-vacia");
    }

    /** La segunda pestaña: el bróker con sus mensajes, sin scroll. */
    @Test
    public void pantallaDeNubeMqtt() {
        View v = inflar(R.layout.activity_nube);
        PestanasNube.mostrar(v, 1);
        ((com.google.android.material.tabs.TabLayout) v.findViewById(R.id.pestanasNube))
                .getTabAt(1).select();

        texto(v, R.id.tvEstadoMqtt, "Conectado a test.mosquitto.org · bodega/mercadito/pedidos");
        escribir(v, R.id.etNubeMensaje, "reponer arroz");

        RecyclerView mensajes = v.findViewById(R.id.rvNubeMensajes);
        MensajeMqttAdapter adaptador = new MensajeMqttAdapter();
        mensajes.setLayoutManager(new LinearLayoutManager(v.getContext()));
        mensajes.setAdapter(adaptador);
        adaptador.actualizar(Arrays.asList(
                new MensajeMqtt("bodega/mercadito/pedidos", "reponer arroz", 1765000060000L, true),
                new MensajeMqtt("bodega/mercadito/pedidos", "reponer arroz", 1765000050000L, false)));
        visible(v, R.id.tvNubeMensajesVacio, View.GONE);
        texto(v, R.id.tvContadorMensajes, "2 mensajes en esta sesión");
        v.findViewById(R.id.btnNubeEnviar).setEnabled(true);

        guardar(v, "13-nube-mqtt");
    }

    private View inflar(int layout) {
        Context tema = new ContextThemeWrapper(
                RuntimeEnvironment.getApplication(), R.style.Theme_SistemaBodegaAppAndroid);
        View raiz = LayoutInflater.from(tema).inflate(layout, null, false);
        // Sin animación la etiqueta flotante salta arriba al instante; con ella,
        // Robolectric la congela a medio camino y se dibuja encima del valor.
        apagarAnimacionDeEtiquetas(raiz);
        // Las pestañas las crea la actividad; acá se hace lo mismo para que la
        // captura muestre la pantalla tal como la ve el usuario.
        View barra = raiz.findViewById(R.id.pestanasNube);
        if (barra instanceof com.google.android.material.tabs.TabLayout) {
            PestanasNube.preparar((com.google.android.material.tabs.TabLayout) barra);
            if (raiz.findViewById(R.id.bloqueMqtt).getVisibility() == View.VISIBLE) {
                ((com.google.android.material.tabs.TabLayout) barra).getTabAt(1).select();
            }
        }
        return raiz;
    }

    private static void apagarAnimacionDeEtiquetas(View vista) {
        if (vista instanceof com.google.android.material.textfield.TextInputLayout) {
            ((com.google.android.material.textfield.TextInputLayout) vista).setHintAnimationEnabled(false);
        }
        if (vista instanceof ViewGroup) {
            ViewGroup grupo = (ViewGroup) vista;
            for (int i = 0; i < grupo.getChildCount(); i++) {
                apagarAnimacionDeEtiquetas(grupo.getChildAt(i));
            }
        }
    }

    /** Los campos del formulario son EditText dentro de TextInputLayout. */
    private static void escribir(View raiz, int id, String valor) {
        View vista = raiz.findViewById(id);
        if (vista instanceof EditText) {
            ((EditText) vista).setText(valor);
        }
    }

    private static void texto(View raiz, int id, String valor) {
        View vista = raiz.findViewById(id);
        if (vista instanceof TextView) {
            ((TextView) vista).setText(valor);
        }
    }

    private static void visible(View raiz, int id, int visibilidad) {
        View vista = raiz.findViewById(id);
        if (vista != null) {
            vista.setVisibility(visibilidad);
        }
    }

    private void guardar(View root, String nombre) {
        int ancho = 780;
        int alto = 2400;
        root.measure(View.MeasureSpec.makeMeasureSpec(ancho, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(alto, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, ancho, alto);

        Bitmap bmp = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));

        File destino = new File(SALIDA, nombre + ".png");
        try (FileOutputStream out = new FileOutputStream(destino)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Exception e) {
            throw new AssertionError("no se pudo escribir " + nombre, e);
        }
        assertTrue("la captura quedó vacía", destino.length() > 10000);
        System.out.println("RENDER " + nombre + " " + destino.length() + " bytes");
    }
}
