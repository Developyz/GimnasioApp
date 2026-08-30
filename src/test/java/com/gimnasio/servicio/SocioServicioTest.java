package com.gimnasio.servicio;

import com.gimnasio.modelo.EstadoCuota;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pruebas de la regla de negocio más importante del sistema: cómo se
 * clasifica a un socio según su fecha de vencimiento.
 */
class SocioServicioTest {

    private final SocioServicio servicio = new SocioServicio();

    @Test
    void sinPagosRegistrados() {
        assertEquals(EstadoCuota.SIN_PAGOS, servicio.calcularEstado(null));
    }

    @Test
    void vencimientoLejanoEstaAlDia() {
        LocalDate vencimiento = LocalDate.now().plusDays(15);
        assertEquals(EstadoCuota.AL_DIA, servicio.calcularEstado(vencimiento));
    }

    @Test
    void vencimientoDentroDeSieteDiasEstaPorVencer() {
        LocalDate vencimiento = LocalDate.now().plusDays(7);
        assertEquals(EstadoCuota.POR_VENCER, servicio.calcularEstado(vencimiento));
    }

    @Test
    void vencimientoHoyEstaPorVencer() {
        assertEquals(EstadoCuota.POR_VENCER, servicio.calcularEstado(LocalDate.now()));
    }

    @Test
    void vencimientoAyerEstaVencido() {
        LocalDate vencimiento = LocalDate.now().minusDays(1);
        assertEquals(EstadoCuota.VENCIDO, servicio.calcularEstado(vencimiento));
    }

    @Test
    void justoOchoDiasAntesTodaviaEstaAlDia() {
        LocalDate vencimiento = LocalDate.now().plusDays(8);
        assertEquals(EstadoCuota.AL_DIA, servicio.calcularEstado(vencimiento));
    }
}
