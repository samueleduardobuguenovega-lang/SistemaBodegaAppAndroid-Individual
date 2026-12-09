package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;

import com.android.sistemabodegaappandroid.db.DatabaseHelper;
import com.android.sistemabodegaappandroid.db.ProductoDao;
import com.android.sistemabodegaappandroid.model.Producto;
import com.android.sistemabodegaappandroid.util.FotosDemo;
import com.android.sistemabodegaappandroid.util.FotosProducto;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Fotos de demostración: se adjuntan solas a los SKU de demo y no tocan nada
 * más. Lo que importa es que un producto del usuario quede intacto y que la
 * segunda pasada no vuelva a hacer trabajo.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FotosDemoTest {

    private Context app;
    private DatabaseHelper helper;
    private ProductoDao productoDao;
    private int idCategoria;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        helper = new DatabaseHelper(app);
        productoDao = new ProductoDao(helper);
        idCategoria = (int) helper.insertCategoria("Abarrotes", "prueba");
    }

    @Test
    public void losSkuDeDemoQuedanConSuFotoYSuArchivo() {
        int idDemo = (int) productoDao.insertarProductoConStockInicial(
                producto("BEB-001", "Agua mineral 1.5 L"), 10, "admin", 0);
        int idPropio = (int) productoDao.insertarProductoConStockInicial(
                producto("SKU-2192728-125", "Bolsa de aseo"), 3, "admin", 0);

        FotosDemo.adjuntar(app, helper.getWritableDatabase());

        Producto demo = productoDao.getProductoById(idDemo);
        assertNotNull("el producto de demo recibe foto", demo.getFotoRuta());
        assertTrue("la foto existe en disco", FotosProducto.existe(demo.getFotoRuta()));
        assertTrue("y es una imagen que se puede mostrar",
                FotosProducto.miniatura(demo.getFotoRuta()) != null);

        Producto propio = productoDao.getProductoById(idPropio);
        assertNull("un producto del usuario no recibe foto prestada", propio.getFotoRuta());
    }

    @Test
    public void laFotoQuePusoElUsuarioNoSePisa() {
        int idDemo = (int) productoDao.insertarProductoConStockInicial(
                producto("ABA-001", "Arroz grado 1 1 kg"), 10, "admin", 0);
        Producto p = productoDao.getProductoById(idDemo);
        p.setFotoRuta("/datos/fotos_productos/foto_del_usuario.jpg");
        assertTrue(productoDao.updateProducto(p));

        FotosDemo.adjuntar(app, helper.getWritableDatabase());

        assertEquals("la foto elegida por el usuario manda",
                "/datos/fotos_productos/foto_del_usuario.jpg",
                productoDao.getProductoById(idDemo).getFotoRuta());
    }

    @Test
    public void correrDosVecesNoDuplicaNiCambiaLaRuta() {
        int idDemo = (int) productoDao.insertarProductoConStockInicial(
                producto("SNK-002", "Papas fritas 180 g"), 10, "admin", 0);
        SQLiteDatabase db = helper.getWritableDatabase();

        FotosDemo.adjuntar(app, db);
        String primera = productoDao.getProductoById(idDemo).getFotoRuta();
        FotosDemo.adjuntar(app, db);
        String segunda = productoDao.getProductoById(idDemo).getFotoRuta();

        assertEquals("misma ruta en la segunda pasada", primera, segunda);
        Bitmap miniatura = FotosProducto.miniatura(segunda);
        assertNotNull("la foto sigue legible despues de la segunda pasada", miniatura);
    }

    @Test
    public void lasDoceFotosDeDemoEstanEnLosAssets() throws Exception {
        String[] skus = {"BEB-001", "BEB-002", "BEB-003", "LAC-001", "LAC-002", "LAC-003",
                "ABA-001", "ABA-002", "ABA-003", "SNK-001", "SNK-002", "LIM-001"};
        for (String sku : skus) {
            try (java.io.InputStream in = app.getAssets().open("fotos_producto/" + sku + ".jpg")) {
                assertTrue("el asset de " + sku + " tiene bytes", in.read() > 0);
            }
        }
    }

    private Producto producto(String sku, String nombre) {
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
