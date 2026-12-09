package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.android.sistemabodegaappandroid.nube.CatalogoNube;
import com.android.sistemabodegaappandroid.nube.MensajeMqtt;
import com.android.sistemabodegaappandroid.nube.MensajeriaMqtt;
import com.android.sistemabodegaappandroid.nube.PanelNube;
import com.android.sistemabodegaappandroid.nube.ProductoNube;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * La pantalla de nube, contra un Firebase y un bróker de mentira.
 *
 * <p>Lo que se fija acá es lo que el docente va a mirar en la demo: que
 * «Enviar a Firebase» mande los datos del formulario, que «Ver lista» muestre
 * lo que hay en la nube, que el mensaje MQTT se publique solo con conexión y
 * que lo que devuelve el bróker se vea en pantalla.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class PanelNubeTest {

    private VistaVigilada vista;
    private CatalogoFalso catalogo;
    private MqttFalso mqtt;
    private PanelNube panel;

    @Before
    public void prepararPanel() {
        vista = new VistaVigilada();
        catalogo = new CatalogoFalso();
        mqtt = new MqttFalso();
        panel = new PanelNube(vista, catalogo, mqtt);
        panel.setAutor("samuel");
    }

    /** Un formulario incompleto no escribe nada en la base externa. */
    @Test
    public void sinNombreNoSeEscribeEnFirebase() {
        panel.guardarProducto("", "Abarrotes", "1990", "4");

        assertNull("no debe haber envío", catalogo.productoEnviado);
        assertEquals("Escribe el nombre del producto", vista.ultimoEstadoFirebase);
    }

    /** El envío lleva lo que se escribió, el autor de la sesión y la hora. */
    @Test
    public void elEnvioLlevaLosDatosDelFormulario() {
        panel.guardarProducto(" Arroz grado 1 ", "Abarrotes", "1.990", "4");

        assertNotNull("debe llamar a Firebase", catalogo.productoEnviado);
        assertEquals("Arroz grado 1", catalogo.productoEnviado.getNombre());
        assertEquals("Abarrotes", catalogo.productoEnviado.getCategoria());
        assertEquals(1990d, catalogo.productoEnviado.getPrecio(), 0.001);
        assertEquals(4, catalogo.productoEnviado.getStock());
        assertEquals("samuel", catalogo.productoEnviado.getAutor());
        assertTrue("la marca de tiempo debe ser real",
                catalogo.productoEnviado.getEnviadoEn() > 1600000000000L);
        assertTrue("mientras viaja se muestra el estado",
                vista.ultimoEstadoFirebase.startsWith("Enviando"));
    }

    /** Cuando Firebase confirma, se avisa y el formulario se limpia. */
    @Test
    public void alGuardarSeAvisaYSeLimpiaElFormulario() {
        panel.guardarProducto("Arroz", "Abarrotes", "1990", "4");
        catalogo.respuesta.alGuardar("Arroz");

        assertEquals("Guardado en Firebase: Arroz", vista.ultimoEstadoFirebase);
        assertTrue("el formulario se limpia para el siguiente producto",
                vista.formularioLimpiado);
    }

    /** Si la base rechaza el envío, el motivo queda a la vista. */
    @Test
    public void siFirebaseFallaSeMuestraElMotivo() {
        panel.guardarProducto("Arroz", "Abarrotes", "1990", "4");
        catalogo.respuesta.alFallar("Permission denied");

        assertEquals("No se pudo guardar: Permission denied", vista.ultimoEstadoFirebase);
        assertFalse("no se limpia el formulario si no se guardó", vista.formularioLimpiado);
    }

    /** «Ver lista almacenada» pinta lo que devuelve Firebase, lo último arriba. */
    @Test
    public void laListaMuestraLosProductosDeFirebase() {
        panel.pedirCatalogo();
        assertTrue("primero se avisa que se está leyendo",
                vista.ultimoEstadoFirebase.startsWith("Leyendo"));

        catalogo.lista.alLlegar(Arrays.asList(
                new ProductoNube("Arroz", "Abarrotes", 1990, 4, 2000L, "samuel"),
                new ProductoNube("Fideos", "Abarrotes", 1200, 9, 1000L, "samuel")));

        assertEquals("2 productos en Firebase", vista.ultimoEstadoFirebase);
        assertEquals(2, vista.productos.size());
        assertEquals("Arroz", vista.productos.get(0).getNombre());
    }

    /** Catálogo vacío se dice con palabras, no con una lista en blanco. */
    @Test
    public void elCatalogoVacioSeAvisa() {
        panel.pedirCatalogo();
        catalogo.lista.alLlegar(new ArrayList<>());

        assertEquals("Firebase no tiene productos todavía", vista.ultimoEstadoFirebase);
        assertTrue("la lista queda vacía", vista.productos.isEmpty());
    }

    /** Sin conexión al bróker no se publica nada: primero se conecta. */
    @Test
    public void sinConexionNoSePublica() {
        panel.enviarMensaje("hola");

        assertTrue("no debe publicar", mqtt.publicados.isEmpty());
        assertEquals("Conecta primero al bróker MQTT", vista.ultimoAviso);
    }

    /** Un mensaje vacío no viaja. */
    @Test
    public void unMensajeVacioNoSePublica() {
        panel.conectarMqtt();
        mqtt.escucha.alConectar("test.mosquitto.org");

        panel.enviarMensaje("   ");

        assertTrue(mqtt.publicados.isEmpty());
        assertEquals("Escribe un mensaje antes de enviarlo", vista.ultimoAviso);
    }

    /** Conectado, el envío publica en el tópico y habilita el botón. */
    @Test
    public void conectadoSePublicaElMensaje() {
        panel.conectarMqtt();
        assertFalse("el envío está bloqueado hasta conectar", vista.ultimoHabilitado);
        assertNotNull("debe pedir conexión al bróker", mqtt.escucha);

        mqtt.escucha.alConectar("test.mosquitto.org · bodega/mercadito/pedidos");

        assertTrue(vista.ultimoHabilitado);
        assertTrue(vista.ultimoEstadoMqtt.startsWith("Conectado"));
        assertTrue(panel.conectadoMqtt());

        panel.enviarMensaje(" reponer arroz ");

        assertEquals(Arrays.asList("reponer arroz"), mqtt.publicados);
        assertEquals(1, panel.mensajes().size());
        assertFalse("el propio mensaje no es entrante", panel.mensajes().get(0).esEntrante());
        assertTrue("el campo se limpia al enviar", vista.mensajeLimpiado);
    }

    /** Lo que devuelve el bróker entra a la lista como recibido y primero. */
    @Test
    public void loQueDevuelveElBrokerSeVeEnLaLista() {
        panel.conectarMqtt();
        mqtt.escucha.alConectar("test.mosquitto.org");

        panel.enviarMensaje("stock actualizado");
        mqtt.escucha.alRecibir(new MensajeMqtt("bodega/mercadito/pedidos",
                "stock actualizado", System.currentTimeMillis(), true));

        assertEquals(2, panel.mensajes().size());
        MensajeMqtt ultimo = panel.mensajes().get(0);
        assertTrue("el recibido queda arriba", ultimo.esEntrante());
        assertEquals("stock actualizado", ultimo.getTexto());
        assertEquals(2, vista.mensajes.size());
    }

    /** La lista de mensajes no crece sin límite durante una demo larga. */
    @Test
    public void laListaDeMensajesTieneTope() {
        panel.conectarMqtt();
        mqtt.escucha.alConectar("test.mosquitto.org");

        for (int i = 0; i < PanelNube.MAXIMO_MENSAJES + 10; i++) {
            mqtt.escucha.alRecibir(new MensajeMqtt("bodega/mercadito/pedidos",
                    "mensaje " + i, System.currentTimeMillis(), true));
        }

        assertEquals(PanelNube.MAXIMO_MENSAJES, panel.mensajes().size());
    }

    /** Mientras el envío está pendiente, el botón queda apagado y no se duplica. */
    @Test
    public void noSeEnviaDosVecesElMismoProducto() {
        panel.guardarProducto("Arroz", "Abarrotes", "1990", "4");
        assertTrue("el botón se apaga durante el envío", vista.enviando);
        assertNotNull(catalogo.productoEnviado);

        panel.guardarProducto("Arroz", "Abarrotes", "1990", "4");
        assertEquals("el segundo toque no llega a Firebase", 1, catalogo.envios);

        catalogo.respuesta.alGuardar("Arroz");
        assertFalse("al terminar el botón vuelve", vista.enviando);
    }

    /** Limpiar el historial vacía la lista sin tocar al bróker. */
    @Test
    public void limpiarElHistorialDejaLaListaVacia() {
        panel.conectarMqtt();
        mqtt.escucha.alConectar("test.mosquitto.org");
        panel.enviarMensaje("hola");
        assertEquals(1, panel.mensajes().size());

        panel.limpiarMensajes();

        assertTrue(panel.mensajes().isEmpty());
        assertTrue(vista.mensajes.isEmpty());

        panel.limpiarMensajes();
        assertEquals("sin mensajes, limpiar solo avisa",
                "Todavía no hay mensajes que limpiar", vista.ultimoAviso);
    }

    /** Si se corta la conexión, el botón de envío se bloquea otra vez. */
    @Test
    public void alDesconectarseSeBloqueaElEnvio() {
        panel.conectarMqtt();
        mqtt.escucha.alConectar("test.mosquitto.org");
        assertTrue(vista.ultimoHabilitado);

        mqtt.escucha.alDesconectar("Se cortó la conexión con el bróker");

        assertFalse(vista.ultimoHabilitado);
        assertFalse(panel.conectadoMqtt());
        assertEquals("Se cortó la conexión con el bróker", vista.ultimoEstadoMqtt);
    }

    /** Al cerrar la pantalla se cierra el cliente MQTT. */
    @Test
    public void alSalirSeCierraElCliente() {
        panel.conectarMqtt();
        panel.cerrar();

        assertTrue("debe desconectar", mqtt.desconectado);
    }

    // ------------------------------------------------------------------ dobles

    /** Vista que anota lo último que le pidió el panel. */
    private static class VistaVigilada implements PanelNube.Vista {
        String ultimoEstadoFirebase = "";
        String ultimoEstadoMqtt = "";
        String ultimoAviso = "";
        List<ProductoNube> productos = new ArrayList<>();
        List<MensajeMqtt> mensajes = new ArrayList<>();
        boolean formularioLimpiado;
        boolean mensajeLimpiado;
        boolean ultimoHabilitado;
        boolean enviando;

        @Override
        public void estadoFirebase(String texto) {
            ultimoEstadoFirebase = texto;
        }

        @Override
        public void estadoMqtt(String texto) {
            ultimoEstadoMqtt = texto;
        }

        @Override
        public void catalogo(List<ProductoNube> lista) {
            productos = lista;
        }

        @Override
        public void mensajes(List<MensajeMqtt> lista) {
            mensajes = lista;
        }

        @Override
        public void aviso(String texto) {
            ultimoAviso = texto;
        }

        @Override
        public void productoEnviado() {
            formularioLimpiado = true;
        }

        @Override
        public void mensajeEnviado() {
            mensajeLimpiado = true;
        }

        @Override
        public void mqttHabilitado(boolean habilitado) {
            ultimoHabilitado = habilitado;
        }

        @Override
        public void enviandoProducto(boolean enCurso) {
            enviando = enCurso;
        }
    }

    /** Catálogo en memoria: guarda lo enviado y responde cuando la prueba quiere. */
    private static class CatalogoFalso implements CatalogoNube {
        ProductoNube productoEnviado;
        Respuesta respuesta;
        Lista lista;
        int envios;

        @Override
        public void guardar(ProductoNube producto, Respuesta respuesta) {
            envios++;
            this.productoEnviado = producto;
            this.respuesta = respuesta;
        }

        @Override
        public void listar(Lista lista) {
            this.lista = lista;
        }
    }

    /** Bróker en memoria: anota lo publicado y entrega la escucha a la prueba. */
    private static class MqttFalso implements MensajeriaMqtt {
        final List<String> publicados = new ArrayList<>();
        Escucha escucha;
        boolean conectado;
        boolean desconectado;

        @Override
        public void conectar(Escucha escucha) {
            this.escucha = escucha;
        }

        @Override
        public void publicar(String texto) {
            publicados.add(texto);
            conectado = true;
        }

        @Override
        public void desconectar() {
            desconectado = true;
            conectado = false;
        }

        @Override
        public boolean conectado() {
            return conectado;
        }
    }
}
