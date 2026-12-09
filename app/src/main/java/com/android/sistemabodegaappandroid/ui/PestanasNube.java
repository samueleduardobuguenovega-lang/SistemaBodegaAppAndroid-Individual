package com.android.sistemabodegaappandroid.ui;

import android.view.View;

import com.android.sistemabodegaappandroid.R;
import com.google.android.material.tabs.TabLayout;

/**
 * Las dos pestañas de la pantalla «Nube».
 *
 * <p>La Unidad III pide dos integraciones distintas —Firebase y un bróker
 * MQTT— y en una sola página la segunda quedaba al final de un scroll largo:
 * quien abría la pantalla veía el formulario de Firebase y no encontraba el
 * bróker. Separadas en pestañas, cada requerimiento ocupa la pantalla completa
 * y queda a un toque.
 */
public final class PestanasNube {

    /** Valores del extra que elige la pestaña al abrir la pantalla. */
    public static final String FIREBASE = "firebase";
    public static final String MQTT = "mqtt";

    private PestanasNube() {
    }

    /** Crea las dos pestañas una sola vez. */
    public static void preparar(TabLayout pestanas) {
        if (pestanas.getTabCount() > 0) {
            return;
        }
        pestanas.addTab(pestanas.newTab().setText(R.string.nube_pestana_firebase));
        pestanas.addTab(pestanas.newTab().setText(R.string.nube_pestana_mqtt));
    }

    /** Traduce el nombre de la pestaña a su posición; sin pedido, Firebase. */
    public static int indiceDe(String pestana) {
        return MQTT.equals(pestana) ? 1 : 0;
    }

    /** Muestra el bloque de la pestaña elegida y esconde el otro. */
    public static void mostrar(View raiz, int indice) {
        View firebase = raiz.findViewById(R.id.bloqueFirebase);
        View mqtt = raiz.findViewById(R.id.bloqueMqtt);
        boolean enMqtt = indice == 1;
        firebase.setVisibility(enMqtt ? View.GONE : View.VISIBLE);
        mqtt.setVisibility(enMqtt ? View.VISIBLE : View.GONE);
    }
}
