package com.android.sistemabodegaappandroid.util;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.android.sistemabodegaappandroid.db.DatabaseHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Fotos de los productos de demostración.
 *
 * <p>Los productos que siembra {@link DemoSeeder} traen una foto incluida en
 * {@code assets/fotos_producto/<SKU>.jpg}: al abrir la app se copia al
 * almacenamiento propio y se anota la ruta en la fila, para que el catálogo no
 * se vea como una lista de nombres sueltos.</p>
 *
 * <p>Tres reglas, para que esto no pise trabajo del usuario:</p>
 * <ul>
 *   <li>solo toca filas con {@code foto_ruta} vacía: si el usuario ya le puso
 *       una foto al producto, esa manda;</li>
 *   <li>solo toca SKU de demostración, o sea los que tienen archivo en assets:
 *       un producto propio nunca recibe una foto prestada;</li>
 *   <li>es idempotente: si el archivo ya está copiado se reutiliza, así que
 *       puede correr en cada arranque sin gastar nada.</li>
 * </ul>
 */
public final class FotosDemo {

    private static final String TAG = "FotosDemo";
    private static final String CARPETA_ASSETS = "fotos_producto";

    private FotosDemo() {
    }

    /**
     * Copia las fotos de demostración que falten, fuera del hilo principal.
     * El callback corre en el hilo de la interfaz y solo si de verdad se adjuntó
     * alguna foto, para no refrescar la lista cuando no hubo cambios.
     */
    public static void adjuntarEnSegundoPlano(Context contexto, Runnable alTerminar) {
        final Context app = contexto.getApplicationContext();
        new Thread(() -> {
            int puestas;
            try {
                DatabaseHelper helper = new DatabaseHelper(app);
                SQLiteDatabase db = helper.getWritableDatabase();
                try {
                    puestas = adjuntar(app, db);
                } finally {
                    helper.close();
                }
            } catch (Exception e) {
                Log.w(TAG, "no se pudieron adjuntar las fotos de demo", e);
                return;
            }
            if (puestas > 0 && alTerminar != null && contexto instanceof android.app.Activity) {
                android.app.Activity actividad = (android.app.Activity) contexto;
                actividad.runOnUiThread(() -> {
                    if (!actividad.isFinishing() && !actividad.isDestroyed()) {
                        alTerminar.run();
                    }
                });
            }
        }, "fotos-demo").start();
    }

    /** Copia las fotos de demostración que falten. Se llama al abrir la app. */
    public static void adjuntar(Context contexto) {
        Context app = contexto.getApplicationContext();
        DatabaseHelper helper = new DatabaseHelper(app);
        SQLiteDatabase db = helper.getWritableDatabase();
        try {
            adjuntar(app, db);
        } finally {
            helper.close();
        }
    }

    /** Variante que trabaja sobre una base ya abierta; devuelve cuántas puso. */
    public static int adjuntar(Context app, SQLiteDatabase db) {
        int puestas = 0;
        try (Cursor c = db.rawQuery("SELECT " + DatabaseHelper.COLUMN_PROD_ID + ", "
                + DatabaseHelper.COLUMN_PROD_SKU + " FROM " + DatabaseHelper.TABLE_PRODUCTO
                + " WHERE " + DatabaseHelper.COLUMN_PROD_FOTO + " IS NULL OR "
                + DatabaseHelper.COLUMN_PROD_FOTO + " = ''", null)) {
            while (c.moveToNext()) {
                int id = c.getInt(0);
                String sku = c.getString(1);
                File foto = copiarSiHaceFalta(app, sku);
                if (foto == null) {
                    continue;
                }
                ContentValues cv = new ContentValues();
                cv.put(DatabaseHelper.COLUMN_PROD_FOTO, foto.getAbsolutePath());
                db.update(DatabaseHelper.TABLE_PRODUCTO, cv,
                        DatabaseHelper.COLUMN_PROD_ID + " = ? AND ("
                                + DatabaseHelper.COLUMN_PROD_FOTO + " IS NULL OR "
                                + DatabaseHelper.COLUMN_PROD_FOTO + " = '')",
                        new String[]{String.valueOf(id)});
                puestas++;
            }
        }
        if (puestas > 0) {
            Log.i(TAG, "fotos de demostracion adjuntadas: " + puestas);
        }
        return puestas;
    }

    /**
     * Deja la foto del SKU en el almacenamiento de la app y devuelve el archivo,
     * o {@code null} cuando ese SKU no tiene foto de demostración.
     */
    private static File copiarSiHaceFalta(Context app, String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            return null;
        }
        String nombre = sku.trim() + ".jpg";
        File destino = new File(FotosProducto.carpeta(app), nombre);
        if (FotosProducto.existe(destino.getAbsolutePath())) {
            return destino;
        }
        try (InputStream entrada = app.getAssets().open(CARPETA_ASSETS + "/" + nombre)) {
            // Se escribe a un temporal y despues se renombra: si el proceso muere
            // a mitad de la copia, no queda un JPEG truncado con nombre valido.
            File temporal = new File(destino.getAbsolutePath() + ".tmp");
            try (OutputStream salida = new FileOutputStream(temporal)) {
                byte[] buffer = new byte[8192];
                int leidos;
                while ((leidos = entrada.read(buffer)) != -1) {
                    salida.write(buffer, 0, leidos);
                }
            }
            if (!temporal.renameTo(destino)) {
                temporal.delete();
                return null;
            }
            return destino;
        } catch (IOException e) {
            // Sin asset para ese SKU: es lo normal en los productos del usuario.
            return null;
        }
    }
}
