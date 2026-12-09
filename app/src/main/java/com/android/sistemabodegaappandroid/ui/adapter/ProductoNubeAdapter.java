package com.android.sistemabodegaappandroid.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.android.sistemabodegaappandroid.R;
import com.android.sistemabodegaappandroid.nube.ProductoNube;

import java.util.ArrayList;
import java.util.List;

/**
 * Lista de productos leídos desde Firebase.
 *
 * <p>Cada fila muestra nombre y la línea de apoyo con categoría, precio y
 * stock. La lista se reemplaza completa en cada lectura: el catálogo de la nube
 * es una foto, no un registro que se edite en pantalla.
 */
public class ProductoNubeAdapter extends RecyclerView.Adapter<ProductoNubeAdapter.ProductoNubeViewHolder> {

    private final List<ProductoNube> productos = new ArrayList<>();

    /** Cambia el contenido de la lista; se llama desde el hilo de interfaz. */
    public void actualizar(List<ProductoNube> nuevos) {
        productos.clear();
        if (nuevos != null) {
            productos.addAll(nuevos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductoNubeViewHolder onCreateViewHolder(@NonNull ViewGroup padre, int tipoVista) {
        View fila = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_producto_nube, padre, false);
        return new ProductoNubeViewHolder(fila);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoNubeViewHolder titular, int posicion) {
        titular.enlazar(productos.get(posicion));
    }

    @Override
    public int getItemCount() {
        return productos.size();
    }

    /** Fila del catálogo en la nube. */
    public static class ProductoNubeViewHolder extends RecyclerView.ViewHolder {

        private final TextView nombre;
        private final TextView detalle;

        ProductoNubeViewHolder(@NonNull View fila) {
            super(fila);
            nombre = fila.findViewById(R.id.tvNombreNube);
            detalle = fila.findViewById(R.id.tvDetalleNube);
        }

        void enlazar(ProductoNube producto) {
            nombre.setText(producto.getNombre());
            detalle.setText(producto.detalle());
        }
    }
}
