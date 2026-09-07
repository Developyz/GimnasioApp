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
    private boolean activo;

    public Plan() {
    }

    /** Plan nuevo o ya existente que se sabe activo (uso general en el resto de la app). */
    public Plan(int id, String nombre, BigDecimal precio, int duracionDias) {
        this(id, nombre, precio, duracionDias, true);
    }

    /**
     * 07/09/2026: agregado para la pantalla de "Planes y precios" — un plan
     * inactivo ("dado de baja", no borrado) deja de ofrecerse para
     * clientes o pagos nuevos, pero los que ya lo tenían asignado no se
     * tocan (mismo criterio que socios.eliminado).
     */
    public Plan(int id, String nombre, BigDecimal precio, int duracionDias, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.duracionDias = duracionDias;
        this.activo = activo;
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

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    /** Así se muestra el plan dentro de un ComboBox en las pantallas. */
    @Override
    public String toString() {
        return nombre + " (" + Moneda.formatear(precio) + ")";
    }
}
