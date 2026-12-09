package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.android.sistemabodegaappandroid.nube.MensajeMqtt;
import com.android.sistemabodegaappandroid.nube.ProductoNube;
import com.android.sistemabodegaappandroid.ui.PestanasNube;
import com.android.sistemabodegaappandroid.ui.adapter.MensajeMqttAdapter;
import com.android.sistemabodegaappandroid.ui.adapter.ProductoNubeAdapter;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.RuntimeEnvironment;

import java.util.Collections;

/**
 * La pantalla de nube tal como se ve: los controles que pide la evaluación y
 * cómo se pinta cada fila.
 *
 * <p>Se infla el layout real con el tema real, sin levantar la actividad (la
 * sesión usa preferencias cifradas y no existen en la JVM). Es la misma
 * verificación que usan las demás pantallas de la app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class NubePantallaTest {

    private View inflar(int layout) {
        Context tema = new android.view.ContextThemeWrapper(
                RuntimeEnvironment.getApplication(), R.style.Theme_SistemaBodegaAppAndroid);
        return LayoutInflater.from(tema).inflate(layout, null, false);
    }

    /** Requerimiento 1: un formulario con sus campos y el botón que envía. */
    @Test
    public void elFormularioDeFirebaseTieneSusCamposYSuBoton() {
        View pantalla = inflar(R.layout.activity_nube);

        assertNotNull(pantalla.findViewById(R.id.etNubeNombre));
        assertNotNull(pantalla.findViewById(R.id.etNubeCategoria));
        assertNotNull(pantalla.findViewById(R.id.etNubePrecio));
        assertNotNull(pantalla.findViewById(R.id.etNubeStock));

        TextView boton = pantalla.findViewById(R.id.btnNubeGuardar);
        assertEquals("Enviar a Firebase", boton.getText().toString());
        assertEquals("Ver lista almacenada",
                ((TextView) pantalla.findViewById(R.id.btnNubeVerLista)).getText().toString());
    }

    /** Requerimiento 2: la lista de lo que hay guardado en la nube. */
    @Test
    public void laListaDeFirebaseExisteYSepuedeVaciar() {
        View pantalla = inflar(R.layout.activity_nube);
        RecyclerView lista = pantalla.findViewById(R.id.rvNubeCatalogo);

        assertNotNull("falta la lista del catálogo", lista);
        ProductoNubeAdapter adaptador = new ProductoNubeAdapter();
        lista.setAdapter(adaptador);

        adaptador.actualizar(Collections.singletonList(
                new ProductoNube("Arroz", "Abarrotes", 1990, 4, 0, "samuel")));
        assertEquals(1, adaptador.getItemCount());

        adaptador.actualizar(Collections.emptyList());
        assertEquals("la lista se puede vaciar", 0, adaptador.getItemCount());
    }

    /** Requerimiento 3: formulario MQTT, conexión y envío. */
    @Test
    public void elFormularioMqttTieneConexionYEnvio() {
        View pantalla = inflar(R.layout.activity_nube);

        assertNotNull(pantalla.findViewById(R.id.etNubeMensaje));
        assertEquals("Conectar",
                ((TextView) pantalla.findViewById(R.id.btnNubeConectar)).getText().toString());

        View enviar = pantalla.findViewById(R.id.btnNubeEnviar);
        assertEquals("Enviar", ((TextView) enviar).getText().toString());
        assertFalse("sin conexión el envío arranca bloqueado", enviar.isEnabled());
        assertNotNull(pantalla.findViewById(R.id.rvNubeMensajes));
    }

    /**
     * La pantalla separa los dos requerimientos en pestañas: al abrirla se ve
     * Firebase y el bróker queda a un toque, sin bajar por toda la página.
     */
    @Test
    public void laNubeSeparaFirebaseDeMqttEnDosPestanas() {
        View pantalla = inflar(R.layout.activity_nube);

        com.google.android.material.tabs.TabLayout pestanas =
                pantalla.findViewById(R.id.pestanasNube);
        assertNotNull("falta la barra de pestañas", pestanas);
        // La actividad las crea al enlazar las vistas; acá se hace lo mismo
        // sobre el layout inflado.
        PestanasNube.preparar(pestanas);
        assertEquals("dos requerimientos, dos pestañas", 2, pestanas.getTabCount());
        assertEquals("Firebase", pestanas.getTabAt(0).getText().toString());
        assertEquals("Mensajes MQTT", pestanas.getTabAt(1).getText().toString());

        assertEquals("al abrir manda Firebase", View.VISIBLE,
                pantalla.findViewById(R.id.bloqueFirebase).getVisibility());
        assertEquals("el bróker arranca fuera de la vista", View.GONE,
                pantalla.findViewById(R.id.bloqueMqtt).getVisibility());

        PestanasNube.mostrar(pantalla, 1);
        assertEquals(View.GONE, pantalla.findViewById(R.id.bloqueFirebase).getVisibility());
        assertEquals(View.VISIBLE, pantalla.findViewById(R.id.bloqueMqtt).getVisibility());

        PestanasNube.mostrar(pantalla, 0);
        assertEquals(View.VISIBLE, pantalla.findViewById(R.id.bloqueFirebase).getVisibility());
        assertEquals(View.GONE, pantalla.findViewById(R.id.bloqueMqtt).getVisibility());
    }

    /** El extra de la pantalla elige la pestaña; el menú usa esto. */
    @Test
    public void laPestanaSePuedePedirPorNombre() {
        assertEquals(0, PestanasNube.indiceDe(PestanasNube.FIREBASE));
        assertEquals(1, PestanasNube.indiceDe(PestanasNube.MQTT));
        assertEquals("sin pedido, Firebase", 0, PestanasNube.indiceDe(null));
    }

    /** Cada fila del catálogo muestra nombre y la línea de apoyo. */
    @Test
    public void laFilaDelCatalogoMuestraNombreYDetalle() {
        Context tema = new android.view.ContextThemeWrapper(
                RuntimeEnvironment.getApplication(), R.style.Theme_SistemaBodegaAppAndroid);
        ViewGroup padre = new FrameLayout(tema);

        ProductoNubeAdapter adaptador = new ProductoNubeAdapter();
        adaptador.actualizar(Collections.singletonList(
                new ProductoNube("Leche entera 1L", "Lácteos", 1250, 7, 0, "samuel")));

        RecyclerView.ViewHolder titular = adaptador.onCreateViewHolder(padre, 0);
        adaptador.onBindViewHolder((ProductoNubeAdapter.ProductoNubeViewHolder) titular, 0);

        assertEquals("Leche entera 1L",
                ((TextView) titular.itemView.findViewById(R.id.tvNombreNube)).getText().toString());
        assertEquals("Lácteos · $1.250 · stock 7",
                ((TextView) titular.itemView.findViewById(R.id.tvDetalleNube)).getText().toString());
    }

    /** La fila MQTT distingue lo enviado de lo que devolvió el bróker. */
    @Test
    public void laFilaMqttDistingueEnviadoDeRecibido() {
        Context tema = new android.view.ContextThemeWrapper(
                RuntimeEnvironment.getApplication(), R.style.Theme_SistemaBodegaAppAndroid);
        ViewGroup padre = new FrameLayout(tema);
        MensajeMqttAdapter adaptador = new MensajeMqttAdapter();

        adaptador.actualizar(Collections.singletonList(
                new MensajeMqtt("bodega/mercadito/pedidos", "llegó el pedido", 0, true)));
        RecyclerView.ViewHolder recibido = adaptador.onCreateViewHolder(padre, 0);
        adaptador.onBindViewHolder((MensajeMqttAdapter.MensajeViewHolder) recibido, 0);

        assertEquals("RECIBIDO DEL BRÓKER",
                ((TextView) recibido.itemView.findViewById(R.id.tvEtiquetaMensaje)).getText().toString());
        assertEquals("llegó el pedido",
                ((TextView) recibido.itemView.findViewById(R.id.tvTextoMensaje)).getText().toString());
        assertTrue("la fila muestra la hora",
                ((TextView) recibido.itemView.findViewById(R.id.tvHoraMensaje))
                        .getText().toString().contains(":"));

        adaptador.actualizar(Collections.singletonList(
                new MensajeMqtt("bodega/mercadito/pedidos", "lo mandé yo", 0, false)));
        RecyclerView.ViewHolder enviado = adaptador.onCreateViewHolder(padre, 0);
        adaptador.onBindViewHolder((MensajeMqttAdapter.MensajeViewHolder) enviado, 0);

        assertEquals("ENVIADO",
                ((TextView) enviado.itemView.findViewById(R.id.tvEtiquetaMensaje)).getText().toString());
    }
}
