package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.view.ContextThemeWrapper;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.sistemabodegaappandroid.util.EdgeToEdgeInsets;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * La hoja del producto escaneado tiene UNA sola acción de registro.
 *
 * Antes había dos botones lado a lado, «Registrar Entrada» y «Registrar
 * Salida»: en pantalla angosta el texto se cortaba en «Registrar» y quedaban
 * dos botones idénticos, sin forma de saber cuál era cuál. El tipo de
 * movimiento ya se elige dentro del diálogo (rgTipoMovimiento), así que la hoja
 * solo necesita una entrada y la barra de navegación necesita su espacio
 * reservado para que la última acción no quede debajo.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w390dp-h844dp-xhdpi")
public class EscanerUnRegistroTest {

    private static final String LAYOUT_HOJA = "src/main/res/layout/dialog_producto_escaneado.xml";
    private static final String ACTIVIDAD_ESCANER =
            "src/main/java/com/android/sistemabodegaappandroid/ui/BarcodeScannerActivity.java";

    @Test
    public void laHojaTieneUnSoloBotonDeRegistro() throws IOException {
        String layout = leer(LAYOUT_HOJA);
        assertFalse("«Registrar Entrada» ya no existe: el tipo se elige en el diálogo",
                layout.contains("btnEscaneadoEntrada"));
        assertFalse("«Registrar Salida» ya no existe: el tipo se elige en el diálogo",
                layout.contains("btnEscaneadoSalida"));
        assertEquals("la hoja necesita exactamente una acción de registro",
                1, contar(layout, "btnEscaneadoRegistrar"));
    }

    @Test
    public void elBotonDeRegistroEsDeAnchoCompletoY48Dp() {
        View hoja = inflar();
        hoja.measure(
                View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        hoja.layout(0, 0, hoja.getMeasuredWidth(), hoja.getMeasuredHeight());

        View boton = hoja.findViewById(id("btnEscaneadoRegistrar"));
        assertNotNull("falta el botón único de registro", boton);
        assertEquals("la acción de registro debe medir 48 dp (96 px a xhdpi)",
                96, boton.getHeight());
        assertEquals("el botón arranca donde termina el padding de su contenedor",
                ((View) boton.getParent()).getPaddingLeft(), boton.getLeft());
        assertEquals("el botón ocupa todo el ancho de la hoja",
                hoja.getMeasuredWidth() - hoja.getPaddingLeft() - hoja.getPaddingRight(),
                boton.getWidth());

        String texto = ((TextView) boton).getText().toString();
        assertFalse("el botón tiene que decir qué hace", texto.trim().isEmpty());
        assertFalse("el texto no puede volver a partirse en dos botones iguales",
                texto.toLowerCase().contains("entrada") || texto.toLowerCase().contains("salida"));
    }

    @Test
    public void laHojaReservaElAltoDeLaBarraDeNavegacion() {
        View hoja = inflar();
        int idRaiz = id("hojaEscaneado");
        assertNotNull("la raíz de la hoja necesita id para aplicar los insets", idRaiz);
        View raiz = hoja.findViewById(idRaiz);
        assertNotNull("la raíz de la hoja no se encontró", raiz);

        EdgeToEdgeInsets.applyBottom(raiz);
        int antes = raiz.getPaddingBottom();
        WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, 0, 0, 66))
                .build();
        ViewCompat.dispatchApplyWindowInsets(raiz, insets);

        assertEquals("la última acción no puede quedar debajo de la barra de navegación",
                antes + 66, raiz.getPaddingBottom());
    }

    @Test
    public void laActividadRegistraConUnaSolaAccion() throws IOException {
        String fuente = leer(ACTIVIDAD_ESCANER);
        assertFalse("ya no hay dos botones que mapear", fuente.contains("tipoDeMovimiento"));
        assertFalse("la actividad no puede seguir buscando el botón viejo de entrada",
                fuente.contains("btnEscaneadoEntrada"));
        assertFalse("la actividad no puede seguir buscando el botón viejo de salida",
                fuente.contains("btnEscaneadoSalida"));
        assertTrue("el registro abre el diálogo de movimiento ya preseleccionado",
                fuente.contains("abrirMovimiento(producto, TipoMovimiento.ENTRADA)"));
        assertTrue("la hoja reserva la barra de navegación al abrirse",
                fuente.contains("EdgeToEdgeInsets.applyBottom("));
    }

    // --- helpers ---

    private View inflar() {
        Context ctx = new ContextThemeWrapper(RuntimeEnvironment.getApplication(),
                R.style.Theme_SistemaBodegaAppAndroid);
        return LayoutInflater.from(ctx).inflate(R.layout.dialog_producto_escaneado, null, false);
    }

    private int id(String nombre) {
        Resources res = RuntimeEnvironment.getApplication().getResources();
        return res.getIdentifier(nombre, "id", RuntimeEnvironment.getApplication().getPackageName());
    }

    private int contar(String texto, String aguja) {
        int total = 0;
        int i = texto.indexOf(aguja);
        while (i >= 0) {
            total++;
            i = texto.indexOf(aguja, i + aguja.length());
        }
        return total;
    }

    private String leer(String relativa) throws IOException {
        Path raiz = Paths.get(System.getProperty("user.dir")).resolve(relativa);
        assertTrue("no existe " + raiz, Files.exists(raiz));
        return new String(Files.readAllBytes(raiz), StandardCharsets.UTF_8);
    }
}
