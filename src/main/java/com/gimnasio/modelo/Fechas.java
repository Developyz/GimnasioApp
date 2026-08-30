package com.gimnasio.modelo;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Formatea fechas para mostrar en pantalla como se usan en Paraguay
 * (día/mes/año, ej. "22/09/2026"). La base de datos sigue guardando las
 * fechas en formato ISO (yyyy-MM-dd) porque así se ordenan y comparan bien;
 * esto es solo para lo que ve el usuario.
 */
public final class Fechas {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Fechas() {
    }

    public static String formatear(LocalDate fecha) {
        return fecha == null ? "" : fecha.format(FORMATO);
    }
}
