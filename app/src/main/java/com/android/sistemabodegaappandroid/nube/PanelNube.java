package com.android.sistemabodegaappandroid.nube;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Cerebro de la pantalla de nube: valida lo que se escribe, habla con Firebase
 * y con el bróker MQTT, y le cuenta a la vista qué mostrar.
 *
 * <p>Está separado de {@code NubeActivity} a propósito. La actividad arma las
 * vistas y le pasa los eventos; acá vive la lógica, que así se puede probar con
 * un Firebase y un bróker de mentira (ver {@code NubeIntegracionTest}) sin
 * emulador ni red. Los eventos del bróker llegan en su propio hilo, por eso
 * todo lo que toca la vista pasa antes por el hilo principal.
 */
public class PanelNube {

    /** Tope de la lista de mensajes: una demo larga no puede comerse la memoria. */
    public static final int MAXIMO_MENSAJES = 50;

    /** Precio con separador de miles chileno: 1.990 o 12.500. */
    private static final Pattern MILES = Pattern.compile("^\\d{1,3}(\\.\\d{3})+$");

    /** Precio ya normalizado: entero o con decimales separados por coma o punto. */
    private static final Pattern PRECIO = Pattern.compile("^\\d+([.,]\\d+)?$");

    /** Lo que la pantalla debe hacer ante cada cambio de estado. */
    public interface Vista {
        void estadoFirebase(String texto);

        void estadoMqtt(String texto);

        void catalogo(List<ProductoNube> productos);

        void mensajes(List<MensajeMqtt> mensajes);

        void aviso(String texto);

        void productoEnviado();

        /** true mientras el envío a Firebase está pendiente: bloquea el botón. */
        void enviandoProducto(boolean enCurso);

        void mensajeEnviado();

        void mqttHabilitado(boolean habilitado);
    }

    private final Vista vista;
    private final CatalogoNube catalogo;
    private final MensajeriaMqtt mensajeria;
    private final Handler principal = new Handler(Looper.getMainLooper());

    private final List<MensajeMqtt> mensajes = new ArrayList<>();
    private boolean conectadoMqtt;
    private boolean enviandoProducto;
    private String autor = "";

    public PanelNube(Vista vista, CatalogoNube catalogo, MensajeriaMqtt mensajeria) {
        this.vista = vista;
        this.catalogo = catalogo;
        this.mensajeria = mensajeria;
    }

    /** Usuario de la sesión: viaja con el producto para saber quién lo envió. */
    public void setAutor(String autor) {
        this.autor = autor == null ? "" : autor;
    }

    // ---------------------------------------------------------------- Firebase

    /**
     * Envía el formulario a Firebase.
     *
     * <p>La validación va primero y no toca la red: si falta el nombre o el
     * precio no es un número, se avisa en el estado y no se envía nada.
     */
    public void guardarProducto(String nombre, String categoria, String precioTexto,
                                String stockTexto) {
        if (enviandoProducto) {
            vista.aviso("Espera: el envío anterior todavía está en curso");
            return;
        }

        String error = validarProducto(nombre, precioTexto, stockTexto);
        if (error != null) {
            vista.estadoFirebase(error);
            return;
        }

        ProductoNube producto = new ProductoNube(nombre, categoria, precioDe(precioTexto),
                stockDe(stockTexto), System.currentTimeMillis(), autor);
        vista.estadoFirebase("Enviando «" + producto.getNombre() + "» a Firebase…");
        enviandoProducto = true;
        vista.enviandoProducto(true);

        catalogo.guardar(producto, new CatalogoNube.Respuesta() {
            @Override
            public void alGuardar(String nombreGuardado) {
                enviandoProducto = false;
                vista.enviandoProducto(false);
                vista.estadoFirebase("Guardado en Firebase: " + nombreGuardado);
                vista.productoEnviado();
            }

            @Override
            public void alFallar(String motivo) {
                enviandoProducto = false;
                vista.enviandoProducto(false);
                vista.estadoFirebase("No se pudo guardar: " + motivo);
            }
        });
    }

    /** Lee el catálogo completo una vez y lo entrega a la lista. */
    public void pedirCatalogo() {
        vista.estadoFirebase("Leyendo el catálogo en Firebase…");
        catalogo.listar(new CatalogoNube.Lista() {
            @Override
            public void alLlegar(List<ProductoNube> productos) {
                int cantidad = productos == null ? 0 : productos.size();
                vista.catalogo(productos == null ? new ArrayList<>() : productos);
                vista.estadoFirebase(cantidad == 0
                        ? "Firebase no tiene productos todavía"
                        : cantidad + (cantidad == 1 ? " producto en Firebase" : " productos en Firebase"));
            }

            @Override
            public void alFallar(String motivo) {
                vista.catalogo(new ArrayList<>());
                vista.estadoFirebase("No se pudo leer el catálogo: " + motivo);
            }
        });
    }

    // ------------------------------------------------------------------- MQTT

    /** Abre la conexión y deja la escucha armada. */
    public void conectarMqtt() {
        vista.estadoMqtt("Conectando a " + ConfiguracionNube.descripcion() + "…");
        vista.mqttHabilitado(false);
        mensajeria.conectar(escucha);
    }

    /** Publica el texto en el tópico del proyecto. */
    public void enviarMensaje(String texto) {
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty()) {
            vista.aviso("Escribe un mensaje antes de enviarlo");
            return;
        }
        if (!conectadoMqtt) {
            vista.aviso("Conecta primero al bróker MQTT");
            return;
        }

        mensajeria.publicar(limpio);
        agregarMensaje(new MensajeMqtt(ConfiguracionNube.TOPICO_MQTT, limpio,
                System.currentTimeMillis(), false));
        vista.mensajeEnviado();
    }

    /** Cierra el cliente al salir de la pantalla. */
    public void cerrar() {
        mensajeria.desconectar();
        conectadoMqtt = false;
    }

    /** Vacía el historial de la sesión; no borra nada en el bróker. */
    public void limpiarMensajes() {
        if (mensajes.isEmpty()) {
            vista.aviso("Todavía no hay mensajes que limpiar");
            return;
        }
        mensajes.clear();
        vista.mensajes(new ArrayList<>());
    }

    /** Foto de los mensajes de la sesión, para pruebas y para la lista. */
    public List<MensajeMqtt> mensajes() {
        return Collections.unmodifiableList(mensajes);
    }

    public boolean conectadoMqtt() {
        return conectadoMqtt;
    }

    /** Eventos del bróker: se traducen a la vista en el hilo principal. */
    private final MensajeriaMqtt.Escucha escucha = new MensajeriaMqtt.Escucha() {
        @Override
        public void alConectar(String destino) {
            enPrincipal(() -> {
                conectadoMqtt = true;
                vista.estadoMqtt("Conectado a " + destino);
                vista.mqttHabilitado(true);
            });
        }

        @Override
        public void alRecibir(MensajeMqtt mensaje) {
            enPrincipal(() -> agregarMensaje(mensaje));
        }

        @Override
        public void alFallar(String motivo) {
            enPrincipal(() -> {
                conectadoMqtt = false;
                vista.estadoMqtt("MQTT: " + motivo);
                vista.mqttHabilitado(false);
            });
        }

        @Override
        public void alDesconectar(String motivo) {
            enPrincipal(() -> {
                conectadoMqtt = false;
                vista.estadoMqtt(motivo);
                vista.mqttHabilitado(false);
            });
        }
    };

    private void agregarMensaje(MensajeMqtt mensaje) {
        mensajes.add(0, mensaje);
        while (mensajes.size() > MAXIMO_MENSAJES) {
            mensajes.remove(mensajes.size() - 1);
        }
        vista.mensajes(new ArrayList<>(mensajes));
    }

    private void enPrincipal(Runnable accion) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            accion.run();
        } else {
            principal.post(accion);
        }
    }

    // ------------------------------------------------------------ Validación

    /**
     * Reglas del formulario, en una función sin efectos: devuelve el primer
     * problema encontrado o {@code null} si se puede enviar.
     */
    public static String validarProducto(String nombre, String precioTexto, String stockTexto) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return "Escribe el nombre del producto";
        }
        if (precioTexto == null || precioTexto.trim().isEmpty()) {
            return "Escribe el precio del producto";
        }
        if (!PRECIO.matcher(normalizarNumero(precioTexto)).matches()) {
            return "El precio debe ser un número, por ejemplo 1990";
        }
        if (!stockTextoValido(stockTexto)) {
            return "El stock debe ser un número entero";
        }
        return null;
    }

    /** Precio en pesos a partir de lo escrito: 1990, 1.990 o 1990,50. */
    public static double precioDe(String texto) {
        String limpio = normalizarNumero(texto).replace(",", ".");
        try {
            return Double.parseDouble(limpio);
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    /** Stock a partir de lo escrito; vacío cuenta como cero. */
    public static int stockDe(String texto) {
        String limpio = normalizarNumero(texto).replace(",", ".");
        if (limpio.isEmpty()) {
            return 0;
        }
        try {
            return (int) Double.parseDouble(limpio);
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    private static boolean stockTextoValido(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return true;
        }
        String limpio = normalizarNumero(texto);
        return !limpio.isEmpty() && limpio.matches("\\d+");
    }

    /**
     * Saca «$», espacios y puntos de miles: «$ 1.990» queda como «1990».
     * Si el punto no separa miles (1.5) se deja, para no romper decimales.
     */
    private static String normalizarNumero(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim().replace("$", "").replace(" ", "").trim();
        if (MILES.matcher(limpio).matches()) {
            limpio = limpio.replace(".", "");
        }
        return limpio;
    }
}
