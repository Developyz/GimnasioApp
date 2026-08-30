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

    public Pago() {
        this.fechaPago = LocalDate.now();
    }

    public Pago(int socioId, LocalDate fechaPago, BigDecimal monto,
                LocalDate fechaVencimiento, String metodoPago) {
        this.socioId = socioId;
        this.fechaPago = fechaPago;
        this.monto = monto;
        this.fechaVencimiento = fechaVencimiento;
        this.metodoPago = metodoPago;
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
}
