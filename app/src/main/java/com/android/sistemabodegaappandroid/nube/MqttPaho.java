package com.android.sistemabodegaappandroid.nube;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cliente MQTT real sobre Eclipse Paho (cliente Java puro, sin el servicio de
 * Android que Paho traía para versiones antiguas).
 *
 * <p>Detalles que importan en un teléfono: la persistencia es
 * {@link MemoryPersistence} porque el directorio por defecto de Paho no es
 * escribible en Android; la conexión y la publicación corren en un hilo propio
 * porque {@code connect()} y {@code publish()} bloquean, y en el hilo principal
 * eso sería un ANR. El identificador de cliente es aleatorio para que dos
 * teléfonos con la misma app no se expulsen mutuamente del bróker.
 *
 * <p>Cada instancia se usa una vez por pantalla: al salir se llama a
 * {@link #desconectar()} y se cierra el hilo.
 */
public class MqttPaho implements MensajeriaMqtt {

    private static final int CALIDAD_SERVICIO = 1;
    private static final int SEGUNDOS_TIMEOUT = 10;
    private static final int SEGUNDOS_KEEPALIVE = 30;

    private final String servidor;
    private final String topico;
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();

    private MqttClient cliente;
    private Escucha escucha;
    private volatile boolean conectado;

    public MqttPaho() {
        this(ConfiguracionNube.SERVIDOR_MQTT, ConfiguracionNube.TOPICO_MQTT);
    }

    public MqttPaho(String servidor, String topico) {
        this.servidor = servidor;
        this.topico = topico;
    }

    @Override
    public void conectar(Escucha escucha) {
        this.escucha = escucha;
        if (conectado) {
            escucha.alConectar(servidor + " · " + topico);
            return;
        }

        hilo.execute(() -> {
            try {
                cliente = crearCliente();
                cliente.connect(opciones());
                cliente.subscribe(topico, CALIDAD_SERVICIO);
                conectado = true;
                escucha.alConectar(servidor + " · " + topico);
            } catch (MqttException error) {
                conectado = false;
                escucha.alFallar(describir(error));
            }
        });
    }

    @Override
    public void publicar(String texto) {
        if (!conectado || cliente == null) {
            escucha.alFallar("Conecta primero al bróker MQTT");
            return;
        }

        hilo.execute(() -> {
            try {
                MqttMessage mensaje = new MqttMessage(texto.getBytes(StandardCharsets.UTF_8));
                mensaje.setQos(CALIDAD_SERVICIO);
                mensaje.setRetained(false);
                cliente.publish(topico, mensaje);
            } catch (MqttException error) {
                escucha.alFallar(describir(error));
            }
        });
    }

    @Override
    public void desconectar() {
        Escucha aviso = escucha;
        if (cliente != null) {
            MqttClient aCerrar = cliente;
            cliente = null;
            try {
                if (aCerrar.isConnected()) {
                    aCerrar.disconnect();
                }
                aCerrar.close();
            } catch (MqttException ignorado) {
                // Cerrar de más no es un error que el usuario deba ver.
            }
        }
        conectado = false;
        if (aviso != null) {
            aviso.alDesconectar("Desconectado");
        }
        hilo.shutdownNow();
    }

    @Override
    public boolean conectado() {
        return conectado;
    }

    private MqttClient crearCliente() throws MqttException {
        String identificador = "mercadito-" + UUID.randomUUID().toString().substring(0, 8);
        MqttClient nuevo = new MqttClient(servidor, identificador, new MemoryPersistence());
        nuevo.setCallback(new MqttCallback() {
            @Override
            public void connectionLost(Throwable causa) {
                conectado = false;
                if (escucha != null) {
                    escucha.alDesconectar("Se cortó la conexión con el bróker");
                }
            }

            @Override
            public void messageArrived(String llegadoDe, MqttMessage mensaje) {
                if (escucha != null) {
                    escucha.alRecibir(new MensajeMqtt(llegadoDe,
                            new String(mensaje.getPayload(), StandardCharsets.UTF_8),
                            System.currentTimeMillis(), true));
                }
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                // La confirmación de entrega no cambia nada en la pantalla.
            }
        });
        return nuevo;
    }

    private MqttConnectOptions opciones() {
        MqttConnectOptions opciones = new MqttConnectOptions();
        opciones.setCleanSession(true);
        opciones.setAutomaticReconnect(true);
        opciones.setConnectionTimeout(SEGUNDOS_TIMEOUT);
        opciones.setKeepAliveInterval(SEGUNDOS_KEEPALIVE);
        return opciones;
    }

    /** Motivo legible para pantalla: código de Paho más su mensaje. */
    private static String describir(MqttException error) {
        String detalle = error.getMessage() == null ? "" : error.getMessage();
        return "MQTT " + error.getReasonCode() + ": " + detalle;
    }
}
