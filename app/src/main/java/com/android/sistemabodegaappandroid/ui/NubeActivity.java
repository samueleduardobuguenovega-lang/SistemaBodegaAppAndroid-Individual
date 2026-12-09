package com.android.sistemabodegaappandroid.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.RecyclerView;

import com.android.sistemabodegaappandroid.LoginActivity;
import com.android.sistemabodegaappandroid.R;
import com.android.sistemabodegaappandroid.db.DatabaseHelper;
import com.android.sistemabodegaappandroid.db.ProductoDao;
import com.android.sistemabodegaappandroid.model.Categoria;
import com.android.sistemabodegaappandroid.model.Producto;
import com.android.sistemabodegaappandroid.nube.CatalogoFirebase;
import com.android.sistemabodegaappandroid.nube.DatosFormulario;
import com.android.sistemabodegaappandroid.nube.ConfiguracionNube;
import com.android.sistemabodegaappandroid.nube.MensajeMqtt;
import com.android.sistemabodegaappandroid.nube.MqttPaho;
import com.android.sistemabodegaappandroid.nube.PanelNube;
import com.android.sistemabodegaappandroid.nube.ProductoNube;
import com.android.sistemabodegaappandroid.session.SessionManager;
import com.android.sistemabodegaappandroid.ui.adapter.MensajeMqttAdapter;
import com.android.sistemabodegaappandroid.ui.adapter.ProductoNubeAdapter;
import com.android.sistemabodegaappandroid.util.EdgeToEdgeInsets;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pantalla «Nube»: la integración de la Unidad III sobre la misma app del
 * semestre.
 *
 * <p>La actividad es delgada a propósito: arma las vistas, entrega los eventos
 * al {@link PanelNube} y dibuja lo que el panel le informa. Toda la lógica
 * —validación, escritura y lectura en Firebase, conexión y mensajes MQTT— vive
 * en el panel, que se prueba sin emulador.
 */
public class NubeActivity extends AppCompatActivity implements PanelNube.Vista {

    /** Extra que abre la pantalla directo en una pestaña (ver {@link PestanasNube}). */
    public static final String EXTRA_PESTANA = "pestana";

    private PanelNube panel;
    private DatabaseHelper dbHelper;
    private final ExecutorService hiloInventario = Executors.newSingleThreadExecutor();
    private ProductoNubeAdapter adaptadorCatalogo;
    private MensajeMqttAdapter adaptadorMensajes;

    private TabLayout pestanas;
    private boolean mqttPedido;

    private TextInputEditText etNombre;
    private TextInputEditText etCategoria;
    private TextInputEditText etPrecio;
    private TextInputEditText etStock;
    private TextInputEditText etMensaje;

    private TextView tvEstadoFirebase;
    private TextView tvEstadoMqtt;
    private TextView tvCatalogoVacio;
    private TextView tvMensajesVacio;
    private TextView tvContadorMensajes;
    private View btnEnviarMqtt;
    private MaterialButton btnGuardar;
    private MaterialButton btnLimpiar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_nube);
        EdgeToEdgeInsets.apply(this, findViewById(R.id.raizNube));

        dbHelper = new DatabaseHelper(this);
        panel = new PanelNube(this, new CatalogoFirebase(), new MqttPaho());
        panel.setAutor(sessionManager.getUsername());

        enlazarVistas();
        enlazarAcciones();
    }

    /** Atajo para que el menú abra la pantalla en la pestaña del bróker. */
    public static Intent intentMqtt(Context contexto) {
        return new Intent(contexto, NubeActivity.class).putExtra(EXTRA_PESTANA, PestanasNube.MQTT);
    }

    private void enlazarVistas() {
        etNombre = findViewById(R.id.etNubeNombre);
        etCategoria = findViewById(R.id.etNubeCategoria);
        etPrecio = findViewById(R.id.etNubePrecio);
        etStock = findViewById(R.id.etNubeStock);
        etMensaje = findViewById(R.id.etNubeMensaje);

        tvEstadoFirebase = findViewById(R.id.tvEstadoFirebase);
        tvEstadoMqtt = findViewById(R.id.tvEstadoMqtt);
        tvCatalogoVacio = findViewById(R.id.tvNubeCatalogoVacio);
        tvMensajesVacio = findViewById(R.id.tvNubeMensajesVacio);
        tvContadorMensajes = findViewById(R.id.tvContadorMensajes);
        btnEnviarMqtt = findViewById(R.id.btnNubeEnviar);
        btnGuardar = findViewById(R.id.btnNubeGuardar);
        btnLimpiar = findViewById(R.id.btnNubeLimpiar);

        ((TextView) findViewById(R.id.tvNubeBroker)).setText(ConfiguracionNube.descripcion());

        pestanas = findViewById(R.id.pestanasNube);
        PestanasNube.preparar(pestanas);

        adaptadorCatalogo = new ProductoNubeAdapter();
        RecyclerView listaCatalogo = findViewById(R.id.rvNubeCatalogo);
        listaCatalogo.setLayoutManager(new LinearLayoutManager(this));
        listaCatalogo.setAdapter(adaptadorCatalogo);

        adaptadorMensajes = new MensajeMqttAdapter();
        RecyclerView listaMensajes = findViewById(R.id.rvNubeMensajes);
        listaMensajes.setLayoutManager(new LinearLayoutManager(this));
        listaMensajes.setAdapter(adaptadorMensajes);
    }

    private void enlazarAcciones() {
        Toolbar barra = findViewById(R.id.toolbarNube);
        barra.setNavigationOnClickListener(v -> finish());

        findViewById(R.id.btnNubeGuardar).setOnClickListener(v ->
                panel.guardarProducto(texto(etNombre), texto(etCategoria),
                        texto(etPrecio), texto(etStock)));

        findViewById(R.id.btnNubeVerLista).setOnClickListener(v -> panel.pedirCatalogo());

        findViewById(R.id.btnNubeDelInventario).setOnClickListener(v -> traerDelInventario());

        findViewById(R.id.btnNubeConectar).setOnClickListener(v -> panel.conectarMqtt());

        btnEnviarMqtt.setOnClickListener(v -> panel.enviarMensaje(texto(etMensaje)));

        btnLimpiar.setOnClickListener(v -> panel.limpiarMensajes());

        pestanas.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                PestanasNube.mostrar(findViewById(R.id.raizNube), tab.getPosition());
                findViewById(R.id.scrollNube).scrollTo(0, 0);
                if (tab.getPosition() == 1) {
                    conectarSiHaceFalta();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        seleccionarPestana(PestanasNube.indiceDe(getIntent().getStringExtra(EXTRA_PESTANA)));
    }

    /** Deja marcada la pestaña pedida y muestra su bloque. */
    private void seleccionarPestana(int indice) {
        PestanasNube.mostrar(findViewById(R.id.raizNube), indice);
        TabLayout.Tab elegida = pestanas.getTabAt(indice);
        if (elegida != null) {
            elegida.select();
        }
        if (indice == 1) {
            conectarSiHaceFalta();
        }
    }

    /**
     * Al entrar a la pestaña del bróker la conexión arranca sola: el botón
     * «Conectar» queda para reintentar cuando el bróker no responde.
     */
    private void conectarSiHaceFalta() {
        if (mqttPedido) {
            return;
        }
        mqttPedido = true;
        panel.conectarMqtt();
    }

    private static String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString();
    }

    // --------------------------------------------------------- PanelNube.Vista

    @Override
    public void estadoFirebase(String texto) {
        tvEstadoFirebase.setText(texto);
    }

    @Override
    public void estadoMqtt(String texto) {
        tvEstadoMqtt.setText(texto);
    }

    @Override
    public void catalogo(List<ProductoNube> productos) {
        adaptadorCatalogo.actualizar(productos);
        boolean vacio = productos == null || productos.isEmpty();
        tvCatalogoVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        findViewById(R.id.rvNubeCatalogo).setVisibility(vacio ? View.GONE : View.VISIBLE);
    }

    @Override
    public void mensajes(List<MensajeMqtt> mensajesRecibidos) {
        adaptadorMensajes.actualizar(mensajesRecibidos);
        int cantidad = mensajesRecibidos == null ? 0 : mensajesRecibidos.size();
        boolean vacio = cantidad == 0;

        tvMensajesVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        findViewById(R.id.rvNubeMensajes).setVisibility(vacio ? View.GONE : View.VISIBLE);
        btnLimpiar.setVisibility(vacio ? View.GONE : View.VISIBLE);
        tvContadorMensajes.setText(vacio
                ? ""
                : getResources().getQuantityString(R.plurals.nube_contador_mensajes, cantidad, cantidad));
    }

    /** Mientras viaja el producto, el botón se apaga para no enviar dos veces. */
    @Override
    public void enviandoProducto(boolean enCurso) {
        btnGuardar.setEnabled(!enCurso);
        btnGuardar.setText(enCurso ? R.string.nube_btn_enviando : R.string.nube_btn_guardar);
    }

    @Override
    public void aviso(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void productoEnviado() {
        etNombre.setText("");
        etPrecio.setText("");
        etStock.setText("");
        etCategoria.setText("");
        etNombre.clearFocus();
    }

    @Override
    public void mensajeEnviado() {
        etMensaje.setText("");
    }

    @Override
    public void mqttHabilitado(boolean habilitado) {
        btnEnviarMqtt.setEnabled(habilitado);
    }

    /**
     * Abre el selector con los productos del inventario local y completa el
     * formulario con el elegido: es el lazo entre la app del semestre y la base
     * externa, en vez de escribir todo de cero.
     *
     * <p>La consulta corre en un hilo propio, igual que el resto de la app: la
     * base SQLite no se toca en el hilo de interfaz.
     */
    private void traerDelInventario() {
        hiloInventario.execute(() -> {
            List<Producto> productos = new ProductoDao(dbHelper).getAllProductos();
            Map<Integer, String> nombresCategoria = new HashMap<>();
            for (Categoria categoria : dbHelper.getCategoriasActivas()) {
                nombresCategoria.put(categoria.getIdCategoria(), categoria.getNombreCategoria());
            }

            List<DatosFormulario> datos = new ArrayList<>();
            for (Producto producto : productos) {
                datos.add(DatosFormulario.desde(producto, nombresCategoria.get(producto.getIdCategoria())));
            }
            runOnUiThread(() -> mostrarInventario(datos));
        });
    }

    private void mostrarInventario(List<DatosFormulario> datos) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (datos.isEmpty()) {
            Toast.makeText(this, R.string.nube_inventario_vacio, Toast.LENGTH_LONG).show();
            return;
        }

        String[] etiquetas = new String[datos.size()];
        for (int i = 0; i < datos.size(); i++) {
            etiquetas[i] = datos.get(i).etiqueta();
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.nube_inventario_titulo)
                .setItems(etiquetas, (dialogo, posicion) -> aplicarDelInventario(datos.get(posicion)))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void aplicarDelInventario(DatosFormulario datos) {
        etNombre.setText(datos.getNombre());
        etCategoria.setText(datos.getCategoria());
        etPrecio.setText(datos.getPrecio());
        etStock.setText(datos.getStock());
        Toast.makeText(this, R.string.nube_inventario_aplicado, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (panel != null) {
            panel.cerrar();
        }
        hiloInventario.shutdownNow();
        super.onDestroy();
    }
}
