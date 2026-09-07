package com.gimnasio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Un pago de cuota registrado para un socio.
 */
public class Pago {

    private int id;
    private int socioId;
    private LocalDate fechaPago;
    private BigDecimal monto;
    private LocalDate fechaVencimiento;
    private String metodoPago;
    // El plan bajo el que se hizo ESTE pago puntual — no necesariamente el
    // plan actual del socio, si después cambió (ver SocioServicio.registrarPago).
    // 0 en pagos de antes de agregar este campo: no hay plan registrado.
    private int planId;
    // 07/09/2026: nombre del plan tal cual estaba en el momento de ESTE
    // pago (no se vuelve a buscar por planId más adelante) — para que el
    // historial no cambie retroactivamente si el plan se renombra después.
    // NULL en pagos de antes de este campo.
    private String planNombre;

    public Pago() {
        this.fechaPago = LocalDate.now();
    }

    public Pago(int socioId, LocalDate fechaPago, BigDecimal monto,
                LocalDate fechaVencimiento, String metodoPago, int planId, String planNombre) {
        this.socioId = socioId;
        this.fechaPago = fechaPago;
        this.monto = monto;
        this.fechaVencimiento = fechaVencimiento;
        this.metodoPago = metodoPago;
        this.planId = planId;
        this.planNombre = planNombre;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getSocioId() {
        return socioId;
    }

    public void setSocioId(int socioId) {
        this.socioId = socioId;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public int getPlanId() {
        return planId;
    }

    public void setPlanId(int planId) {
        this.planId = planId;
    }

    public String getPlanNombre() {
        return planNombre;
    }

    public void setPlanNombre(String planNombre) {
        this.planNombre = planNombre;
    }
}
