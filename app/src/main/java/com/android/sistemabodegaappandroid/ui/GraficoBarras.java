package com.android.sistemabodegaappandroid.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.android.sistemabodegaappandroid.R;
import com.android.sistemabodegaappandroid.model.BarraGrafico;

import java.util.ArrayList;
import java.util.List;

/**
 * Grafico de barras horizontales dibujado a mano.
 *
 * <p>Es una vista propia y no una libreria: el proyecto no usa dependencias de
 * graficos y agregar una por tres barras seria peso muerto en el APK. Cada fila
 * lleva etiqueta, barra proporcional y el valor ya formateado, con la barra mas
 * larga siempre al 100% del ancho disponible.</p>
 */
public class GraficoBarras extends View {

    private static final int ALTO_FILA_DP = 46;
    private static final float FRACCION_ETIQUETA = 0.42f;
    private static final float FRACCION_VALOR = 0.24f;
    private static final float ALTO_BARRA_DP = 12;

    private final List<BarraGrafico> barras = new ArrayList<>();

    private final Paint pincelBarra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pincelBarraFondo = new Paint(Paint.ANTI_ALIAS_FLAG);
    // TextPaint y no Paint: TextUtils.ellipsize necesita medir con el pincel
    // exacto con el que se va a dibujar.
    private final android.text.TextPaint pincelEtiqueta =
            new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pincelValor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectangulo = new RectF();

    private String textoVacio;

    public GraficoBarras(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        inicializar(context);
    }

    public GraficoBarras(Context context) {
        super(context);
        inicializar(context);
    }

    private void inicializar(Context contexto) {
        float densidad = getResources().getDisplayMetrics().density;

        pincelBarra.setColor(ContextCompat.getColor(contexto, R.color.primary));
        pincelBarraFondo.setColor(ContextCompat.getColor(contexto, R.color.primary_container));

        pincelEtiqueta.setColor(ContextCompat.getColor(contexto, R.color.text_primary));
        pincelEtiqueta.setTextSize(13 * getResources().getDisplayMetrics().scaledDensity);

        pincelValor.setColor(ContextCompat.getColor(contexto, R.color.text_secondary));
        pincelValor.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        pincelValor.setTextAlign(Paint.Align.RIGHT);

        textoVacio = contexto.getString(R.string.panel_grafico_vacio);
        setMinimumHeight((int) (ALTO_FILA_DP * densidad));
    }

    /** Reemplaza las barras y vuelve a medir: la altura depende de cuantas son. */
    public void setBarras(List<BarraGrafico> nuevas) {
        barras.clear();
        if (nuevas != null) {
            barras.addAll(nuevas);
        }
        requestLayout();
        invalidate();
    }

    public int getCantidadBarras() {
        return barras.size();
    }

    @Override
    protected void onMeasure(int anchoSpec, int altoSpec) {
        int ancho = resolveSize(getSuggestedMinimumWidth(), anchoSpec);
        float densidad = getResources().getDisplayMetrics().density;
        int filas = Math.max(1, barras.size());
        int altoDeseado = (int) (filas * ALTO_FILA_DP * densidad)
                + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(ancho, resolveSize(altoDeseado, altoSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float densidad = getResources().getDisplayMetrics().density;
        float altoFila = ALTO_FILA_DP * densidad;
        float altoBarra = ALTO_BARRA_DP * densidad;

        int izquierda = getPaddingLeft();
        int derecha = getWidth() - getPaddingRight();
        int anchoUtil = derecha - izquierda;

        if (barras.isEmpty()) {
            canvas.drawText(textoVacio, izquierda,
                    getPaddingTop() + altoFila * 0.7f, pincelEtiqueta);
            return;
        }

        float anchoEtiqueta = anchoUtil * FRACCION_ETIQUETA;
        float anchoValor = anchoUtil * FRACCION_VALOR;
        float inicioBarra = izquierda + anchoEtiqueta;
        float finBarra = derecha - anchoValor;

        double mayor = 0;
        for (BarraGrafico barra : barras) {
            mayor = Math.max(mayor, barra.getValor());
        }
        if (mayor <= 0) {
            mayor = 1;
        }

        for (int i = 0; i < barras.size(); i++) {
            BarraGrafico barra = barras.get(i);
            float techoFila = getPaddingTop() + i * altoFila;
            float lineaTexto = techoFila + altoFila * 0.45f;

            CharSequence etiqueta = android.text.TextUtils.ellipsize(
                    barra.getEtiqueta(), pincelEtiqueta, anchoEtiqueta - 8 * densidad,
                    android.text.TextUtils.TruncateAt.END);
            canvas.drawText(etiqueta.toString(), izquierda, lineaTexto, pincelEtiqueta);

            float centro = techoFila + altoFila * 0.62f;
            rectangulo.set(inicioBarra, centro - altoBarra / 2f, finBarra, centro + altoBarra / 2f);
            canvas.drawRoundRect(rectangulo, altoBarra / 2f, altoBarra / 2f, pincelBarraFondo);

            float largo = (float) (barra.getValor() / mayor) * (finBarra - inicioBarra);
            if (largo > 0) {
                rectangulo.set(inicioBarra, centro - altoBarra / 2f,
                        inicioBarra + largo, centro + altoBarra / 2f);
                canvas.drawRoundRect(rectangulo, altoBarra / 2f, altoBarra / 2f, pincelBarra);
            }

            canvas.drawText(barra.getDetalle(), derecha, lineaTexto, pincelValor);
        }
    }
}
