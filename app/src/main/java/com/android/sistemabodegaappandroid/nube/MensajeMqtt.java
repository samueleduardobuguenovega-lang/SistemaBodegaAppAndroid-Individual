package com.android.sistemabodegaappandroid.nube;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Un mensaje que pasó por el bróker MQTT, en cualquier dirección.
 *
 * <p>La pantalla muestra las dos direcciones en la misma lista y las distingue
 * con una etiqueta: lo que se envió y lo que volvió del bróker. Ver un mensaje
 * «enviado» seguido de su «recibido» con el mismo texto es la prueba de que el
 * cliente está suscrito y el servidor respondió.
 */
public class MensajeMqtt {

    private final String topico;
    private final String texto;
    private final long hora;
    private final boolean entrante;

    public MensajeMqtt(String topico, String texto, long hora, boolean entrante) {
        this.topico = topico == null ? "" : topico;
        this.texto = texto == null ? "" : texto;
        this.hora = hora;
        this.entrante = entrante;
    }

    public String getTopico() {
        return topico;
    }

    public String getTexto() {
        return texto;
    }

    public long getHora() {
        return hora;
    }

    /** true si lo entregó el bróker; false si lo publicó esta app. */
    public boolean esEntrante() {
        return entrante;
    }

    /** Hora corta para la fila: basta con hora, minuto y segundo. */
    public String horaComoTexto() {
        return new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(hora));
    }
}
