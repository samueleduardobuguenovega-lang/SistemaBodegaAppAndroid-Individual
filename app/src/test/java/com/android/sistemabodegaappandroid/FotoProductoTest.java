package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;

import androidx.appcompat.view.ContextThemeWrapper;

import com.android.sistemabodegaappandroid.db.DatabaseHelper;
import com.android.sistemabodegaappandroid.db.ProductoDao;
import com.android.sistemabodegaappandroid.model.Producto;
import com.android.sistemabodegaappandroid.util.FotosProducto;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Foto del producto: la columna que la guarda, el round-trip en la base y la
 * miniatura que se pinta en el catálogo y en el formulario.
 *
 * <p>En la base se guarda la RUTA y el archivo vive en el almacenamiento de la
 * app: por eso hay dos cosas que probar por separado, la fila y el archivo.</p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w390dp-h844dp-xhdpi")
public class FotoProductoTest {

    private DatabaseHelper helper;
    private ProductoDao productoDao;
    private int idCategoria;

    @Before
    public void setUp() {
        helper = new DatabaseHelper(RuntimeEnvironment.getApplication());
        productoDao = new ProductoDao(helper);
        idCategoria = (int) helper.insertCategoria("Abarrotes", "prueba");
    }

    @Test
    public void laMigracionV10AgregaLaColumnaSinPerderProductos() {
        // Base tal como la dejaba la v9: sin la columna de foto. El SQLite de
        // esta plataforma no soporta ALTER TABLE ... DROP COLUMN, así que la
        // tabla se rehace con las columnas de la v9 copiando las filas.
        SQLiteDatabase db = helper.getWritableDatabase();
        long idProducto = productoDao.insertarProductoConStockInicial(
                producto("SKU-VIEJO", "Producto de antes", 10), 10, "admin", 0);
        assertTrue("el producto viejo se creo", idProducto > 0);

        String columnasV9 = String.join(", ",
                DatabaseHelper.COLUMN_PROD_ID,
                DatabaseHelper.COLUMN_PROD_SKU,
                DatabaseHelper.COLUMN_PROD_CODIGO_BARRAS,
                DatabaseHelper.COLUMN_PROD_UNIDAD_MEDIDA,
                DatabaseHelper.COLUMN_PROD_NOMBRE,
                DatabaseHelper.COLUMN_PROD_DESCRIPCION,
                DatabaseHelper.COLUMN_PROD_PRECIO_COSTO,
                DatabaseHelper.COLUMN_PROD_PRECIO_VENTA,
                DatabaseHelper.COLUMN_PROD_STOCK_ACTUAL,
                DatabaseHelper.COLUMN_PROD_STOCK_MINIMO,
                DatabaseHelper.COLUMN_PROD_ID_CATEGORIA,
                DatabaseHelper.COLUMN_PROD_ID_PROVEEDOR,
                DatabaseHelper.COLUMN_PROD_ACTIVO);

        db.execSQL("PRAGMA foreign_keys=OFF");
        // legacy_alter_table deja la FK de MOVIMIENTO apuntando a PRODUCTO: sin
        // esto el renombre la reescribe a PRODUCTO_V9 y el DROP la rompe.
        db.execSQL("PRAGMA legacy_alter_table=ON");
        db.execSQL("ALTER TABLE " + DatabaseHelper.TABLE_PRODUCTO + " RENAME TO PRODUCTO_V9");
        db.execSQL("CREATE TABLE " + DatabaseHelper.TABLE_PRODUCTO + " ("
                + DatabaseHelper.COLUMN_PROD_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + DatabaseHelper.COLUMN_PROD_SKU + " TEXT NOT NULL UNIQUE, "
                + DatabaseHelper.COLUMN_PROD_CODIGO_BARRAS + " TEXT UNIQUE, "
                + DatabaseHelper.COLUMN_PROD_UNIDAD_MEDIDA + " TEXT, "
                + DatabaseHelper.COLUMN_PROD_NOMBRE + " TEXT NOT NULL, "
                + DatabaseHelper.COLUMN_PROD_DESCRIPCION + " TEXT, "
                + DatabaseHelper.COLUMN_PROD_PRECIO_COSTO + " REAL NOT NULL DEFAULT 0, "
                + DatabaseHelper.COLUMN_PROD_PRECIO_VENTA + " REAL NOT NULL DEFAULT 0, "
                + DatabaseHelper.COLUMN_PROD_STOCK_ACTUAL + " INTEGER NOT NULL DEFAULT 0, "
                + DatabaseHelper.COLUMN_PROD_STOCK_MINIMO + " INTEGER NOT NULL DEFAULT 0, "
                + DatabaseHelper.COLUMN_PROD_ID_CATEGORIA + " INTEGER NOT NULL, "
                + DatabaseHelper.COLUMN_PROD_ID_PROVEEDOR + " INTEGER, "
                + DatabaseHelper.COLUMN_PROD_ACTIVO + " INTEGER NOT NULL DEFAULT 1)");
        db.execSQL("INSERT INTO " + DatabaseHelper.TABLE_PRODUCTO + " (" + columnasV9 + ") "
                + "SELECT " + columnasV9 + " FROM PRODUCTO_V9");
        db.execSQL("DROP TABLE PRODUCTO_V9");
        db.execSQL("PRAGMA legacy_alter_table=OFF");
        db.execSQL("PRAGMA foreign_keys=ON");

        assertFalse("la base queda como la v9, sin foto_ruta", tieneColumnaFoto(db));
        db.setVersion(9);
        db.close();

        // Al reabrir corre onUpgrade(9 -> 10).
        DatabaseHelper migrado = new DatabaseHelper(RuntimeEnvironment.getApplication());
        SQLiteDatabase despues = migrado.getWritableDatabase();

        assertTrue("v10 agrega PRODUCTO.foto_ruta", tieneColumnaFoto(despues));
        Producto recuperado = new ProductoDao(migrado).getProductoById((int) idProducto);
        assertNotNull("la fila del producto sobrevive a la migracion", recuperado);
        assertEquals("Producto de antes", recuperado.getNombre());
        assertNull("un producto viejo queda legitimamente sin foto",
                recuperado.getFotoRuta());
    }

    @Test
    public void laFotoSeGuardaYSeLeeConElProducto() {
        long id = productoDao.insertarProductoConStockInicial(
                producto("SKU-FOTO", "Con foto", 10), 10, "admin", 0);
        Producto guardado = productoDao.getProductoById((int) id);
        assertNull("recien creado no tiene foto", guardado.getFotoRuta());

        String ruta = "/datos/app/fotos_productos/producto_123.jpg";
        guardado.setFotoRuta(ruta);
        assertTrue(productoDao.updateProducto(guardado));

        Producto conFoto = productoDao.getProductoById((int) id);
        assertEquals("la ruta vuelve tal cual se guardo", ruta, conFoto.getFotoRuta());
        assertTrue(conFoto.tieneFoto());

        Producto enLista = productoDao.getAllProductos().get(0);
        assertEquals("el listado tambien trae la foto", ruta, enLista.getFotoRuta());

        // Quitar la foto la deja en NULL, no en cadena vacia.
        conFoto.setFotoRuta(null);
        assertTrue(productoDao.updateProducto(conFoto));
        assertNull(productoDao.getProductoById((int) id).getFotoRuta());
    }

    @Test
    public void unaRutaSinArchivoNoDevuelveMiniatura() {
        assertNull("sin ruta no hay miniatura", FotosProducto.miniatura(null));
        assertNull("ruta en blanco tampoco", FotosProducto.miniatura("   "));
        assertNull("archivo inexistente no rompe", FotosProducto.miniatura("/no/existe.jpg"));
        assertFalse(FotosProducto.existe("/no/existe.jpg"));
    }

    @Test
    public void laMiniaturaSeDecodificaReducidaYNoEntera() throws Exception {
        File archivo = new File(FotosProducto.carpeta(RuntimeEnvironment.getApplication()),
                "prueba_" + System.nanoTime() + ".jpg");
        Bitmap original = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888);
        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            original.compress(Bitmap.CompressFormat.JPEG, 90, salida);
        }
        assertTrue("la foto de prueba existe", FotosProducto.existe(archivo.getAbsolutePath()));

        Bitmap miniatura = FotosProducto.miniatura(archivo.getAbsolutePath());
        assertNotNull("la miniatura se decodifica", miniatura);
        assertTrue("no se carga la foto entera: " + miniatura.getWidth() + "px",
                miniatura.getWidth() < 1600);
        assertTrue("sigue siendo una imagen usable", miniatura.getWidth() > 0
                && miniatura.getHeight() > 0);

        archivo.delete();
    }

    @Test
    public void elCatalogoYElFormularioTienenLaFotoEnLaInterfaz() {
        Context contexto = new ContextThemeWrapper(RuntimeEnvironment.getApplication(),
                R.style.Theme_SistemaBodegaAppAndroid);

        View fila = LayoutInflater.from(contexto).inflate(R.layout.item_producto, null, false);
        assertNotNull("la tarjeta del catalogo muestra la miniatura de la foto",
                fila.findViewById(R.id.ivFotoProducto));
        assertTrue(fila.findViewById(R.id.ivFotoProducto) instanceof ImageView);

        View formulario = LayoutInflater.from(contexto)
                .inflate(R.layout.activity_producto_form, null, false);
        assertNotNull("el formulario tiene la vista previa de la foto",
                formulario.findViewById(R.id.ivFotoFormulario));
        assertNotNull("y el boton para tomarla", formulario.findViewById(R.id.btnTomarFoto));
        View quitar = formulario.findViewById(R.id.btnQuitarFoto);
        assertNotNull("y el boton para quitarla", quitar);
        assertEquals("quitar arranca oculto: solo aparece con foto",
                View.GONE, quitar.getVisibility());
    }

    // --- helpers ---

    private boolean tieneColumnaFoto(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("PRAGMA table_info(" + DatabaseHelper.TABLE_PRODUCTO + ")",
                null)) {
            int indice = c.getColumnIndexOrThrow("name");
            while (c.moveToNext()) {
                if (DatabaseHelper.COLUMN_PROD_FOTO.equals(c.getString(indice))) {
                    return true;
                }
            }
        }
        return false;
    }

    private Producto producto(String sku, String nombre, int stock) {
        Producto p = new Producto();
        p.setSkuCodigo(sku);
        p.setNombre(nombre);
        p.setPrecioCosto(700);
        p.setPrecioVenta(1000);
        p.setStockMinimo(5);
        p.setIdCategoria(idCategoria);
        p.setUnidadMedida("UNIDAD");
        p.setActivo(1);
        return p;
    }
}
