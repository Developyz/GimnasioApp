package com.gimnasio.modelo;

import java.math.BigDecimal;

/**
 * Un plan que el gimnasio vende (ej. "Mensual musculación").
 */
public class Plan {

    private int id;
    private String nombre;
    private BigDecimal precio;
    private int duracionDias;

    public Plan() {
    }

    public Plan(int id, String nombre, BigDecimal precio, int duracionDias) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.duracionDias = duracionDias;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public int getDuracionDias() {
        return duracionDias;
    }

    public void setDuracionDias(int duracionDias) {
        this.duracionDias = duracionDias;
    }

    /** Así se muestra el plan dentro de un ComboBox en las pantallas. */
    @Override
    public String toString() {
        return nombre + " (" + Moneda.formatear(precio) + ")";
    }
}
