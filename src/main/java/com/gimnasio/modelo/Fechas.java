package com.gimnasio.modelo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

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

    /**
     * 07/09/2026: para encabezados de reportes ("Agosto 2026"). El nombre
     * del mes sale en minúscula con Locale es/PY, así que se capitaliza
     * la primera letra a mano.
     */
    public static String formatearMes(YearMonth mes) {
        if (mes == null) {
            return "";
        }
        DateTimeFormatter formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("es", "PY"));
        String texto = mes.format(formatoMes);
        return texto.substring(0, 1).toUpperCase(new Locale("es", "PY")) + texto.substring(1);
    }
}
