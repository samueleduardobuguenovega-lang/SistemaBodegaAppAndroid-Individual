package com.android.sistemabodegaappandroid.nube;

/**
 * Puntos de configuración de la integración de la Unidad III en un solo lugar.
 *
 * El bróker y el tópico son constantes de la aplicación porque la demo se hace
 * siempre contra el mismo servidor público; cambiarlos es tocar estas dos
 * líneas y nada más. La ruta del catálogo es el nodo raíz dentro de Firebase
 * Realtime Database.
 */
public final class ConfiguracionNube {

    /** Bróker público de pruebas: no pide usuario ni clave, alcanza para la demo. */
    public static final String SERVIDOR_MQTT = "tcp://test.mosquitto.org:1883";

    /** Tópico propio del proyecto; no se cruza con el de otros alumnos. */
    public static final String TOPICO_MQTT = "bodega/mercadito/pedidos";

    /** Nodo raíz donde se guardan los productos enviados a Firebase. */
    public static final String RUTA_CATALOGO = "catalogo";

    private ConfiguracionNube() {
        // Clase de constantes: no se instancia.
    }

    /** Texto para la interfaz: qué servidor y qué tópico se están usando. */
    public static String descripcion() {
        return SERVIDOR_MQTT.replace("tcp://", "") + " · " + TOPICO_MQTT;
    }
}
