package com.gimnasio.modelo;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Formatea montos en guaraníes (Gs.), sin decimales y con separador de
 * miles como se usan habitualmente en Paraguay (ej. "Gs. 150.000").
 */
public final class Moneda {

    private static final NumberFormat FORMATO = NumberFormat.getNumberInstance(new Locale("es", "PY"));

    static {
        FORMATO.setMaximumFractionDigits(0);
        FORMATO.setMinimumFractionDigits(0);
    }

    private Moneda() {
    }

    public static String formatear(BigDecimal monto) {
        if (monto == null) {
            return "Gs. 0";
        }
        return "Gs. " + FORMATO.format(monto);
    }
}
