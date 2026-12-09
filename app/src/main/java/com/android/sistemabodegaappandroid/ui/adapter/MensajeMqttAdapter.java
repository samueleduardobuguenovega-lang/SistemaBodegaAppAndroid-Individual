package com.android.sistemabodegaappandroid.ui.adapter;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.android.sistemabodegaappandroid.R;
import com.android.sistemabodegaappandroid.nube.MensajeMqtt;

import java.util.ArrayList;
import java.util.List;

/**
 * Lista de mensajes del bróker MQTT.
 *
 * <p>Las dos direcciones comparten lista y se distinguen por etiqueta y color:
 * lo que salió de la app y lo que el bróker devolvió. Ver el mismo texto como
 * «Enviado» y luego como «Recibido» es la demostración de que el cliente está
 * suscrito al tópico.
 */
public class MensajeMqttAdapter extends RecyclerView.Adapter<MensajeMqttAdapter.MensajeViewHolder> {

    private final List<MensajeMqtt> mensajes = new ArrayList<>();

    /** Cambia el contenido de la lista; se llama desde el hilo de interfaz. */
    public void actualizar(List<MensajeMqtt> nuevos) {
        mensajes.clear();
        if (nuevos != null) {
            mensajes.addAll(nuevos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MensajeViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipoVista) {
        View fila = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_mensaje_nube, padre, false);
        return new MensajeViewHolder(fila);
    }

    @Override
    public void onBindViewHolder(@NonNull MensajeViewHolder titular, int posicion) {
        titular.enlazar(mensajes.get(posicion));
    }

    @Override
    public int getItemCount() {
        return mensajes.size();
    }

    /** Fila de mensaje: etiqueta de dirección, texto y hora. */
    public static class MensajeViewHolder extends RecyclerView.ViewHolder {

        private final TextView etiqueta;
        private final TextView texto;
        private final TextView hora;

        MensajeViewHolder(@NonNull View fila) {
            super(fila);
            etiqueta = fila.findViewById(R.id.tvEtiquetaMensaje);
            texto = fila.findViewById(R.id.tvTextoMensaje);
            hora = fila.findViewById(R.id.tvHoraMensaje);
        }

        void enlazar(MensajeMqtt mensaje) {
            boolean entrante = mensaje.esEntrante();
            etiqueta.setText(entrante ? R.string.nube_mqtt_recibido : R.string.nube_mqtt_enviado);
            etiqueta.setTextColor(ContextCompat.getColor(itemView.getContext(),
                    entrante ? R.color.seccion_movimientos : R.color.primary));
            // El recibido va en negrita: es la prueba de que el bróker respondió.
            etiqueta.setTypeface(null, entrante ? Typeface.BOLD : Typeface.NORMAL);
            texto.setText(mensaje.getTexto());
            hora.setText(mensaje.horaComoTexto());
        }
    }
}
