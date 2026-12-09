package com.android.sistemabodegaappandroid.model;

/**
 * Una barra del centro de control: que se mide, cuanto vale y como se lee.
 *
 * <p>El texto ya viene formateado (unidades, pesos o stock) porque cada grafico
 * mide cosas distintas y el formateo de pesos vive en
 * {@link com.android.sistemabodegaappandroid.util.FormatoMoneda}.</p>
 */
public class BarraGrafico {

    private final String etiqueta;
    private final double valor;
    private final String detalle;

    public BarraGrafico(String etiqueta, double valor, String detalle) {
        this.etiqueta = etiqueta != null ? etiqueta : "";
        this.valor = valor;
        this.detalle = detalle != null ? detalle : "";
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public double getValor() {
        return valor;
    }

    public String getDetalle() {
        return detalle;
    }
}
