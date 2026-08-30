package com.gimnasio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Combina un socio con su plan, su próximo vencimiento, el monto de su
 * último pago y el estado calculado de su cuota. Es lo que efectivamente
 * se muestra en las tablas de la interfaz (listado de socios, alertas,
 * dashboard).
 */
public class SocioConEstado {

    private final Socio socio;
    private final Plan plan;
    private final LocalDate proximoVencimiento;
    private final BigDecimal ultimoMonto;
    private final EstadoCuota estado;

    public SocioConEstado(Socio socio, Plan plan, LocalDate proximoVencimiento,
                           BigDecimal ultimoMonto, EstadoCuota estado) {
        this.socio = socio;
        this.plan = plan;
        this.proximoVencimiento = proximoVencimiento;
        this.ultimoMonto = ultimoMonto;
        this.estado = estado;
    }

    public Socio getSocio() {
        return socio;
    }

    public Plan getPlan() {
        return plan;
    }

    public LocalDate getProximoVencimiento() {
        return proximoVencimiento;
    }

    public BigDecimal getUltimoMonto() {
        return ultimoMonto;
    }

    public EstadoCuota getEstado() {
        return estado;
    }
}
