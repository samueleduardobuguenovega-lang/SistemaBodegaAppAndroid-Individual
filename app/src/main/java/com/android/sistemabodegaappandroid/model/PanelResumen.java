package com.android.sistemabodegaappandroid.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Todo lo que muestra el centro de control para un periodo y una categoria.
 *
 * <p>Se arma en una sola pasada del DAO para que la pantalla no dispare una
 * consulta por tarjeta: son cinco consultas agregadas sobre las mismas tablas
 * y el usuario cambia de periodo con un toque.</p>
 */
public class PanelResumen {

    private long unidadesVendidas;
    private long montoVendido;
    private long unidadesEntradas;
    private int productosActivos;
    private int productosStockBajo;
    private long valorInventario;

    private final List<BarraGrafico> masVendidos = new ArrayList<>();
    private final List<BarraGrafico> sinVentas = new ArrayList<>();
    private final List<BarraGrafico> porCategoria = new ArrayList<>();

    public long getUnidadesVendidas() {
        return unidadesVendidas;
    }

    public void setUnidadesVendidas(long unidadesVendidas) {
        this.unidadesVendidas = unidadesVendidas;
    }

    public long getMontoVendido() {
        return montoVendido;
    }

    public void setMontoVendido(long montoVendido) {
        this.montoVendido = montoVendido;
    }

    public long getUnidadesEntradas() {
        return unidadesEntradas;
    }

    public void setUnidadesEntradas(long unidadesEntradas) {
        this.unidadesEntradas = unidadesEntradas;
    }

    public int getProductosActivos() {
        return productosActivos;
    }

    public void setProductosActivos(int productosActivos) {
        this.productosActivos = productosActivos;
    }

    public int getProductosStockBajo() {
        return productosStockBajo;
    }

    public void setProductosStockBajo(int productosStockBajo) {
        this.productosStockBajo = productosStockBajo;
    }

    public long getValorInventario() {
        return valorInventario;
    }

    public void setValorInventario(long valorInventario) {
        this.valorInventario = valorInventario;
    }

    public List<BarraGrafico> getMasVendidos() {
        return masVendidos;
    }

    public List<BarraGrafico> getSinVentas() {
        return sinVentas;
    }

    public List<BarraGrafico> getPorCategoria() {
        return porCategoria;
    }

    /** true cuando el periodo no tiene ninguna salida registrada. */
    public boolean isSinVentasEnElPeriodo() {
        return unidadesVendidas == 0;
    }
}
