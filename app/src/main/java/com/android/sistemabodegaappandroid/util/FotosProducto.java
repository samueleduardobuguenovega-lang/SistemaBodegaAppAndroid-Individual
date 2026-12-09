package com.android.sistemabodegaappandroid.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.LruCache;

import androidx.core.content.FileProvider;

import java.io.File;

/**
 * Fotos de producto: donde se guardan, como se capturan y como se leen sin
 * comerse la memoria.
 *
 * <p>La foto vive como archivo en el almacenamiento privado de la app y en la
 * base queda solo la ruta. Una foto de camara pesa varios MB; guardarla como
 * BLOB convertiria cada consulta del catalogo en una lectura de megabytes.</p>
 *
 * <p>Al listar se decodifica con {@code inSampleSize}, asi una foto de 4000px
 * de ancho no se carga entera para pintar una miniatura de 56dp, y el resultado
 * se guarda en una cache en memoria: al hacer scroll la misma foto no se vuelve
 * a decodificar en cada pasada.</p>
 */
public final class FotosProducto {

    private static final String CARPETA = "fotos_productos";

    /** Lado maximo, en pixeles, de la miniatura que se decodifica para las listas. */
    public static final int LADO_MINIATURA = 320;

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(24) {
        @Override
        protected int sizeOf(String clave, Bitmap valor) {
            return Math.max(1, valor.getAllocationByteCount() / 1024);
        }
    };

    private FotosProducto() {
    }

    /** Carpeta privada de fotos, creada si no existe. */
    public static File carpeta(Context contexto) {
        File directorio = new File(contexto.getExternalFilesDir(null), CARPETA);
        if (!directorio.exists() && !directorio.mkdirs()) {
            directorio = new File(contexto.getFilesDir(), CARPETA);
            if (!directorio.exists()) {
                directorio.mkdirs();
            }
        }
        return directorio;
    }

    /**
     * Archivo nuevo y vacio para que la camara escriba la captura.
     *
     * El nombre lleva la marca de tiempo: dos capturas seguidas no se pisan y
     * una foto vieja no se reemplaza hasta que se confirme el guardado.
     */
    public static File archivoNuevo(Context contexto) {
        return new File(carpeta(contexto), "producto_" + System.currentTimeMillis() + ".jpg");
    }

    /** URI compartible con la camara para escribir en ese archivo. */
    public static Uri uriParaCamara(Context contexto, File archivo) {
        return FileProvider.getUriForFile(contexto,
                contexto.getPackageName() + ".fileprovider", archivo);
    }

    /**
     * Miniatura de la foto, o {@code null} si no hay ruta, el archivo no existe
     * o no se puede decodificar (por ejemplo, un JPG corrupto).
     */
    public static Bitmap miniatura(String ruta) {
        return miniatura(ruta, LADO_MINIATURA);
    }

    public static Bitmap miniatura(String ruta, int ladoDeseado) {
        if (ruta == null || ruta.trim().isEmpty()) {
            return null;
        }
        String clave = ruta + "@" + ladoDeseado;
        Bitmap cacheado = CACHE.get(clave);
        if (cacheado != null) {
            return cacheado;
        }

        File archivo = new File(ruta);
        if (!archivo.exists() || archivo.length() == 0) {
            return null;
        }

        BitmapFactory.Options medidas = new BitmapFactory.Options();
        medidas.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(ruta, medidas);
        if (medidas.outWidth <= 0 || medidas.outHeight <= 0) {
            return null;
        }

        int muestra = 1;
        int ladoMenor = Math.min(medidas.outWidth, medidas.outHeight);
        while (ladoMenor / (muestra * 2) >= ladoDeseado) {
            muestra *= 2;
        }

        BitmapFactory.Options lectura = new BitmapFactory.Options();
        lectura.inSampleSize = muestra;
        Bitmap bitmap = BitmapFactory.decodeFile(ruta, lectura);
        if (bitmap != null) {
            CACHE.put(clave, bitmap);
        }
        return bitmap;
    }

    /** Borra el archivo de una foto que ya no se usa. No falla si no existe. */
    public static void borrar(String ruta) {
        if (ruta == null || ruta.trim().isEmpty()) {
            return;
        }
        CACHE.remove(ruta + "@" + LADO_MINIATURA);
        File archivo = new File(ruta);
        if (archivo.exists()) {
            archivo.delete();
        }
    }

    /** true cuando la ruta apunta a un archivo de foto que existe. */
    public static boolean existe(String ruta) {
        return ruta != null && !ruta.trim().isEmpty() && new File(ruta).exists();
    }
}
