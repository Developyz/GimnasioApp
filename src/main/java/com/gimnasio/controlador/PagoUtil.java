package com.gimnasio.controlador;

import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.Plan;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

import java.math.BigDecimal;
import java.util.function.Consumer;

/**
 * Lógica de montos de pago compartida entre las pantallas que la usan (alta
 * de un cliente nuevo, registro de pago de uno existente, y la corrección de
 * un pago ya cargado): formato con punto de miles mientras se escribe,
 * parseo/validación de lo tipeado, y el aviso de confirmación cuando el
 * monto no coincide con el precio del plan.
 */
final class PagoUtil {

    /** Nadie paga menos que esto por una cuota; por debajo es casi seguro un error de tipeo. */
    static final BigDecimal MONTO_MINIMO = new BigDecimal("100000");

    private PagoUtil() {
    }

    /**
     * Hace que un campo de monto se vea con punto de miles mientras se
     * escribe (150000 → 150.000), para que sea más fácil de leer y de
     * notar si falta o sobra un cero. parsear() vuelve a sacar el punto
     * para quedarse solo con los dígitos.
     */
    static void aplicarFormatoDeMiles(TextField campo) {
        campo.setTextFormatter(new TextFormatter<String>(cambio -> {
            String textoNuevo = cambio.getControlNewText();
            String soloDigitos = textoNuevo.replaceAll("[^0-9]", "");
            if (soloDigitos.isEmpty()) {
                cambio.setText("");
                cambio.setRange(0, cambio.getControlText().length());
                return cambio;
            }
            if (soloDigitos.length() > 12) {
                soloDigitos = soloDigitos.substring(0, 12);
            }

            int digitosAntesDelCursor = contarDigitos(
                    textoNuevo.substring(0, Math.min(cambio.getCaretPosition(), textoNuevo.length())));
            String formateado = formatearConPuntoDeMiles(soloDigitos);

            int nuevoCursor = 0;
            int digitosVistos = 0;
            while (nuevoCursor < formateado.length() && digitosVistos < digitosAntesDelCursor) {
                if (Character.isDigit(formateado.charAt(nuevoCursor))) {
                    digitosVistos++;
                }
                nuevoCursor++;
            }

            cambio.setText(formateado);
            cambio.setRange(0, cambio.getControlText().length());
            cambio.setCaretPosition(nuevoCursor);
            cambio.setAnchor(nuevoCursor);
            return cambio;
        }));
    }

    /**
     * En guaraníes no se usan decimales, así que se acepta cualquier forma
     * habitual de escribir el monto (150000, 150.000, 150,000) descartando
     * los separadores de miles. Si no es válido, devuelve null y avisa el
     * motivo a través de mostrarError.
     */
    static BigDecimal parsear(String texto, Consumer<String> mostrarError) {
        if (texto == null || texto.isBlank()) {
            mostrarError.accept("Ingresá el monto del pago.");
            return null;
        }
        String soloDigitos = texto.trim().replaceAll("[^0-9]", "");
        if (soloDigitos.isEmpty()) {
            mostrarError.accept("El monto tiene que ser un número (ej. 150000).");
            return null;
        }
        BigDecimal monto = new BigDecimal(soloDigitos);
        if (monto.compareTo(MONTO_MINIMO) < 0) {
            mostrarError.accept("El monto mínimo de una cuota es " + Moneda.formatear(MONTO_MINIMO)
                    + ". Revisá que no falte un cero.");
            return null;
        }
        return monto;
    }

    /**
     * Si el monto ingresado no es exactamente el precio del plan elegido
     * multiplicado por la cantidad de meses (por ejemplo, se seleccionó
     * "Mensual con entrenador" pero se tipeó el monto del plan normal, o se
     * pusieron 3 meses pero el monto solo alcanza para 2), se le pide
     * confirmar antes de registrar el pago, para frenar errores de tipeo
     * sin bloquear un descuento o un cobro distinto hecho a propósito.
     */
    static boolean confirmarSiNoCoincideConPlan(Plan plan, BigDecimal monto, int meses) {
        BigDecimal precioPlan = plan == null ? null : plan.getPrecio();
        if (precioPlan == null) {
            return true;
        }
        BigDecimal precioEsperado = precioPlan.multiply(BigDecimal.valueOf(meses));
        if (monto.compareTo(precioEsperado) == 0) {
            return true;
        }

        String detalleMeses = meses == 1 ? "" : " × " + meses + " meses";
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "Ingresaste " + Moneda.formatear(monto) + ", pero el plan \"" + plan.getNombre()
                        + "\" cuesta " + Moneda.formatear(precioPlan) + detalleMeses
                        + " (" + Moneda.formatear(precioEsperado) + " en total).\n\n¿Confirmás que el monto es correcto?",
                ButtonType.CANCEL, ButtonType.OK);
        confirmacion.setHeaderText("El monto no coincide con el plan elegido");
        Dialogos.aplicarTema(confirmacion);
        return confirmacion.showAndWait().filter(boton -> boton == ButtonType.OK).isPresent();
    }

    private static int contarDigitos(String texto) {
        int contador = 0;
        for (int i = 0; i < texto.length(); i++) {
            if (Character.isDigit(texto.charAt(i))) {
                contador++;
            }
        }
        return contador;
    }

    private static String formatearConPuntoDeMiles(String soloDigitos) {
        StringBuilder resultado = new StringBuilder();
        int contador = 0;
        for (int i = soloDigitos.length() - 1; i >= 0; i--) {
            resultado.append(soloDigitos.charAt(i));
            contador++;
            if (contador % 3 == 0 && i != 0) {
                resultado.append('.');
            }
        }
        return resultado.reverse().toString();
    }
}
