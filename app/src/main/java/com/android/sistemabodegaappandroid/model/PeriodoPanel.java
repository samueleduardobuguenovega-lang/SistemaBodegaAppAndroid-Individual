package com.android.sistemabodegaappandroid.model;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Ventana de tiempo del centro de control.
 *
 * <p>Las ventanas son moviles y terminan hoy: «Semana» son los ultimos 7 dias,
 * no la semana del calendario. Para una bodega eso es lo util —el lunes el
 * dueno quiere ver lo que paso los ultimos dias, no lo que paso desde el lunes
 * anterior— y evita que un domingo el panel quede vacio.</p>
 *
 * <p>Las fechas de MOVIMIENTO se guardan como texto canonico
 * {@code yyyy-MM-dd HH:mm:ss}, asi que comparar con {@code >=} es comparar
 * instantes: el formato ordena igual que el tiempo.</p>
 */
public enum PeriodoPanel {

    HOY("Hoy", 0),
    SEMANA("Semana", 6),
    MES("Mes", 29),
    SEMESTRE("Semestre", 179),
    ANIO("Año", 364);

    /** Formato canonico con el que se persisten las fechas de movimiento. */
    public static final String FORMATO_FECHA = "yyyy-MM-dd HH:mm:ss";

    private final String etiqueta;
    private final int diasAtras;

    PeriodoPanel(String etiqueta, int diasAtras) {
        this.etiqueta = etiqueta;
        this.diasAtras = diasAtras;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Cantidad de dias completos que cubre la ventana, contando hoy. */
    public int getDias() {
        return diasAtras + 1;
    }

    /**
     * Inicio de la ventana, ya formateado para comparar contra MOVIMIENTO.fecha.
     *
     * @param ahora instante de referencia en milisegundos
     * @return fecha canonica del comienzo del dia de arranque
     */
    public String desde(long ahora) {
        Calendar calendario = Calendar.getInstance();
        calendario.setTimeInMillis(ahora);
        calendario.add(Calendar.DAY_OF_YEAR, -diasAtras);
        calendario.set(Calendar.HOUR_OF_DAY, 0);
        calendario.set(Calendar.MINUTE, 0);
        calendario.set(Calendar.SECOND, 0);
        calendario.set(Calendar.MILLISECOND, 0);
        return new SimpleDateFormat(FORMATO_FECHA, Locale.US)
                .format(new Date(calendario.getTimeInMillis()));
    }
}
