package com.android.sistemabodegaappandroid.nube;

/**
 * Cliente MQTT visto desde la pantalla: conectar, publicar y escuchar.
 *
 * <p>Igual que con {@link CatalogoNube}, la interfaz permite probar el
 * comportamiento de la pantalla sin bróker; {@link MqttPaho} es la
 * implementación real.
 */
public interface MensajeriaMqtt {

    /** Abre la conexión y se suscribe al tópico del proyecto. */
    void conectar(Escucha escucha);

    /** Publica un texto en el tópico del proyecto. */
    void publicar(String texto);

    /** Cierra la conexión; la app la llama al salir de la pantalla. */
    void desconectar();

    boolean conectado();

    /** Eventos del bróker. Llegan en el hilo del cliente, no en el de la interfaz. */
    interface Escucha {
        void alConectar(String destino);

        void alRecibir(MensajeMqtt mensaje);

        void alFallar(String motivo);

        void alDesconectar(String motivo);
    }
}
