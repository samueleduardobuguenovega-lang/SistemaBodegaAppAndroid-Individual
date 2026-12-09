package com.android.sistemabodegaappandroid;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Verifica las tres brechas de cumplimiento cerradas contra el documento de
 * casos de uso: RF-08 (baja lógica de productos), la asociación de proveedores
 * a los movimientos de entrada y el flujo alternativo 4a del CU-01 (login).
 *
 * Son tests JVM puros que leen las fuentes como texto con Files.walk desde el
 * directorio de trabajo del módulo app: no necesitan dispositivo ni Robolectric
 * porque validan estructura, no comportamiento en runtime.
 */
public class CasosDeUsoFaltantesTest {

    // --- RF-08: baja lógica de productos ---

    /**
     * La BD está en la versión 9: v6 agregó codigo_barras y unidad_medida a
     * PRODUCTO (CU-03), v7 suma los índices y las fechas en formato ordenable,
     * v8 el documento y el motivo de cada movimiento (CU-04 / CU-05) y v9 el
     * permiso INFORMES de los roles que ya existían (RF-19), todo con migración
     * incremental sobre los datos existentes.
     */
    @Test
    public void databaseVersionDiez() throws IOException {
        String fuente = leer("DatabaseHelper.java");
        assertTrue("DATABASE_VERSION debe valer 10",
                fuente.matches("(?s).*DATABASE_VERSION\\s*=\\s*10\\s*;.*"));
        assertTrue("La migración debe cubrir el paso a la versión 8",
                fuente.contains("oldVersion < 8"));
        assertTrue("La migración debe cubrir el paso a la versión 9",
                fuente.contains("oldVersion < 9"));
        assertTrue("La migración debe cubrir el paso a la versión 10 (foto del producto)",
                fuente.contains("oldVersion < 10"));
    }

    /** La migración v4 debe usar ALTER TABLE incremental, nunca DROP TABLE. */
    @Test
    public void onUpgradeAplicaLaMigracionDeLaVersionCuatroSinBorrarTablas() throws IOException {
        String fuente = leer("DatabaseHelper.java");
        String cuerpo = entre(fuente, "public void onUpgrade(", "private void insertInitialSeedData");
        assertFalse("La migración no debe contener DROP TABLE", cuerpo.contains("DROP TABLE"));
        assertTrue("La migración debe cubrir la versión 4", cuerpo.contains("oldVersion < 4"));
        assertTrue("La migración debe agregar la columna con ALTER TABLE",
                cuerpo.contains("ALTER TABLE"));
        assertTrue("La migración debe sumar id_proveedor a MOVIMIENTO",
                cuerpo.contains("COLUMN_MOV_ID_PROVEEDOR"));
    }

    /** El DDL compartido por onCreate y onUpgrade debe incluir la columna. */
    @Test
    public void elMovimientoRegistraElProveedorEnElDdl() throws IOException {
        String fuente = leer("DatabaseHelper.java");
        int inicio = fuente.indexOf("\"CREATE TABLE IF NOT EXISTS \" + TABLE_MOVIMIENTO");
        assertTrue("Falta el CREATE TABLE de MOVIMIENTO", inicio >= 0);
        int fin = fuente.indexOf("CREATE TABLE IF NOT EXISTS", inicio + 10);
        String bloque = fuente.substring(inicio, fin > 0 ? fin : fuente.length());
        assertTrue("MOVIMIENTO debe declarar id_proveedor",
                bloque.contains("COLUMN_MOV_ID_PROVEEDOR"));
    }

    /** RF-08: el DAO necesita el método de baja lógica, no solo updateProducto. */
    @Test
    public void productoDaoTieneUpdateProductoEstado() throws IOException {
        String dao = leer("ProductoDao.java");
        assertTrue("ProductoDao debe exponer updateProductoEstado",
                dao.contains("updateProductoEstado"));
        assertTrue("La baja lógica debe escribir activo",
                dao.contains("COLUMN_PROD_ACTIVO"));
    }

    /** El formulario debe exponer la acción de deshabilitar solo en edición. */
    @Test
    public void productoFormActivityReferenciaElBotonDeDeshabilitar() throws IOException {
        String activity = leer("ProductoFormActivity.java");
        assertTrue("El formulario debe referenciar btnDeshabilitarProducto",
                activity.contains("btnDeshabilitarProducto"));
        assertTrue("La baja lógica debe pasar por updateProductoEstado",
                activity.contains("updateProductoEstado"));
    }

    // --- Asociación de proveedores a los movimientos de entrada ---

    /** El DAO debe persistir el proveedor en el INSERT del MOVIMIENTO. */
    @Test
    public void actualizarStockRegistraElProveedorDeLaEntrada() throws IOException {
        String dao = leer("ProductoDao.java");
        assertTrue("actualizarStock debe aceptar el id del proveedor",
                dao.contains("int idProveedor"));
        assertTrue("El INSERT del movimiento debe guardar COLUMN_MOV_ID_PROVEEDOR",
                dao.contains("COLUMN_MOV_ID_PROVEEDOR"));
    }

    /** El modelo debe exponer el proveedor para leerlo del historial. */
    @Test
    public void movimientoExponeElProveedor() throws IOException {
        String modelo = leer("Movimiento.java");
        assertTrue("Movimiento debe tener el campo idProveedor",
                modelo.contains("private int idProveedor"));
        assertTrue("Movimiento debe leer id_proveedor en el SELECT",
                leer("ProductoDao.java").contains("indiceProveedor"));
    }

    /** El diálogo debe ofrecer el selector de proveedor para la entrada. */
    @Test
    public void elDialogoDeMovimientoTieneSelectorDeProveedor() throws IOException {
        String dialogo = leer("dialog_movimiento_stock.xml");
        assertTrue("El diálogo debe incluir spinnerProveedorMovimiento",
                dialogo.contains("spinnerProveedorMovimiento"));
        assertTrue("El selector debe vivir en un contenedor ocultable",
                dialogo.contains("contenedorProveedorMovimiento"));
        // La visibilidad la alterna la implementación única del diálogo: el
        // formulario ya no tiene su propia copia del código.
        String implementacion = leer("MovimientoStockDialog.java");
        assertTrue("El diálogo debe alternar la visibilidad según el tipo",
                implementacion.contains("contenedorProveedorMovimiento"));
        assertTrue("La entrada debe resolver el proveedor elegido",
                implementacion.contains("idProveedorElegido"));
    }

    // --- CU-01, flujo alternativo 4a ---

    /** Tras credenciales inválidas el foco debe volver al campo de usuario. */
    @Test
    public void loginDevuelveElFocoAlUsuarioTrasElError() throws IOException {
        String login = leer("LoginActivity.java");
        assertTrue("Login debe devolver el foco con requestFocus",
                login.contains("requestFocus"));
        assertTrue("Login debe limpiar la contraseña con setText",
                login.contains("setText(\"\")"));
    }

    // --- helpers ---

    /** Localiza un archivo por nombre recorriendo el árbol del módulo. */
    private Path buscarArchivo(String nombre) throws IOException {
        Path directorio = Paths.get(System.getProperty("user.dir"));
        List<Path> raices = new ArrayList<>();
        Path src = directorio.resolve("src");
        if (Files.isDirectory(src)) {
            raices.add(src);
        }
        raices.add(directorio);
        if (directorio.getParent() != null) {
            raices.add(directorio.getParent());
        }

        for (Path raiz : raices) {
            Path encontrado = buscarEn(raiz, nombre);
            if (encontrado != null) {
                return encontrado;
            }
        }
        return null;
    }

    /** Recorre una raíz con Files.walk y devuelve la primera coincidencia exacta. */
    private Path buscarEn(Path raiz, String nombre) throws IOException {
        if (!Files.isDirectory(raiz)) {
            return null;
        }
        try (Stream<Path> flujo = Files.walk(raiz)) {
            return flujo
                    .filter(Files::isRegularFile)
                    .filter(ruta -> ruta.getFileName().toString().equals(nombre))
                    // Evita confundir la fuente con los artefactos generados.
                    .filter(ruta -> !ruta.toString().replace('\\', '/').contains("/build/"))
                    .filter(ruta -> !ruta.toString().replace('\\', '/').contains("/.git/"))
                    .filter(ruta -> !ruta.toString().replace('\\', '/').contains("/.gradle/"))
                    .findFirst()
                    .orElse(null);
        }
    }

    // --- RF-27: los permisos del rol autorizan de verdad ---

    /**
     * La administración de usuarios y roles se decide por el permiso USUARIOS de
     * ROL.permisos, no por el nombre del rol: comparar contra "Administrador"
     * deja fuera a cualquier rol nuevo que sí tenga el permiso y deja entrar a
     * cualquiera que se llame igual.
     */
    @Test
    public void laAdministracionSeAutorizaPorPermisoYNoPorNombreDeRol() throws IOException {
        String fuente = leer("UserRoleAdminActivity.java");
        assertTrue("Debe evaluar el permiso USUARIOS con Permisos.tiene",
                fuente.contains("Permisos.tiene"));
        assertTrue("Debe consultar los permisos del rol en la base",
                fuente.contains("getPermisosDeRol"));
        assertFalse("No debe comparar contra el nombre literal del rol",
                fuente.contains("\"Administrador\".equalsIgnoreCase"));
    }

    /** El panel no puede mostrar un módulo que el rol no tiene habilitado. */
    @Test
    public void elPanelEscondeLosModulosSinPermiso() throws IOException {
        String fuente = leer("MainActivity.java");
        assertTrue("El panel debe consultar los permisos de la sesión",
                fuente.contains("tienePermiso"));
        assertTrue("El acceso a usuarios y roles depende del permiso USUARIOS",
                fuente.contains("Permisos.USUARIOS"));
    }

    /** Cada módulo revalida el permiso al abrirse: ocultar el botón no basta. */
    @Test
    public void losModulosRevalidanElPermisoAlAbrirse() throws IOException {
        assertTrue("Productos exige el permiso PRODUCTOS",
                leer("ProductosActivity.java").contains("AccesoModulo.permitido"));
        assertTrue("Proveedores exige el permiso PROVEEDORES",
                leer("ProveedoresActivity.java").contains("AccesoModulo.permitido"));
        assertTrue("Categorías exige el permiso CATEGORIAS",
                leer("CategoriasActivity.java").contains("AccesoModulo.permitido"));
    }
    // --- Migración v5: si los permisos autorizan, tienen que existir ---

    /**
     * Una columna que pasa a autorizar el acceso no puede quedar en NULL en las
     * filas que ya existían: sin relleno, toda instalación que se actualice queda
     * con los módulos negados, incluido el administrador.
     */
    @Test
    public void laMigracionCincoRellenaLosPermisosDeLosRolesExistentes() throws IOException {
        String fuente = leer("DatabaseHelper.java");
        String migracion = entre(fuente, "if (oldVersion < 5) {", "    }");
        assertTrue("La migración v5 debe rellenar los permisos de los roles que ya existían",
                migracion.contains("rellenarPermisosDeRolesExistentes(db)"));

        String relleno = entre(fuente, "private void rellenarPermisosDeRolesExistentes",
                "private boolean columnaExisteEnTabla");
        assertTrue("El relleno va por UPDATE sobre ROL", relleno.contains("UPDATE \" + TABLE_ROL"));
        assertTrue("El administrador recibe los cinco módulos",
                relleno.contains("USUARIOS,PRODUCTOS,CATEGORIAS,PROVEEDORES,MOVIMIENTOS"));
        assertTrue("El resto conserva el acceso de inventario de la versión anterior",
                relleno.contains("PRODUCTOS,CATEGORIAS,PROVEEDORES,MOVIMIENTOS"));
        assertTrue("Solo se tocan las filas sin permisos", relleno.contains("IS NULL"));
    }

    private String leer(String nombre) throws IOException {
        Path archivo = buscarArchivo(nombre);
        assertNotNull("Archivo no encontrado: " + nombre, archivo);
        return new String(Files.readAllBytes(archivo), StandardCharsets.UTF_8);
    }

    /** Extrae el texto entre dos marcadores únicos; falla si alguno falta. */
    private String entre(String fuente, String inicio, String fin) {
        int i = fuente.indexOf(inicio);
        assertTrue("No se encontró el marcador de inicio: " + inicio, i >= 0);
        int j = fuente.indexOf(fin, i + inicio.length());
        assertTrue("No se encontró el marcador de fin: " + fin, j > i);
        return fuente.substring(i, j);
    }
}
