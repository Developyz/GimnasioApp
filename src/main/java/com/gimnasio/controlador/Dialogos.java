package com.gimnasio.controlador;

import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Las ventanas de Alert/Dialog de JavaFX son popups aparte y no heredan
 * solas el estilo del resto de la app: sin esto salen con el tema claro
 * por defecto aunque todo lo demás sea oscuro, y con el ícono genérico de
 * Java en vez del logo del programa. Cada pantalla que muestra un Alert
 * (error, aviso, confirmación) llama a este método justo después de
 * crearlo para que combine con el resto de la app.
 */
final class Dialogos {

    private Dialogos() {
    }

    static void aplicarTema(Dialog<?> dialogo) {
        dialogo.getDialogPane().getStylesheets()
                .add(Dialogos.class.getResource("/styles/app.css").toExternalForm());
        dialogo.getDialogPane().getStyleClass().add("dialogo-oscuro");
        aplicarIcono(dialogo);
    }

    private static void aplicarIcono(Dialog<?> dialogo) {
        Window ventana = dialogo.getDialogPane().getScene().getWindow();
        if (ventana instanceof Stage) {
            ((Stage) ventana).getIcons().add(
                    new Image(Dialogos.class.getResourceAsStream("/img/icono.png")));
        }
    }

    /**
     * Arma, tematiza y muestra un Alert de error. Antes cada controlador
     * tenía su propia copia casi idéntica de este código (una por
     * pantalla); ahora es un solo lugar, así que si el día de mañana
     * cambia cómo se ven los errores, se cambia acá una sola vez.
     */
    static void mostrarError(String encabezado, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensaje);
        alerta.setHeaderText(encabezado);
        aplicarTema(alerta);
        alerta.showAndWait();
    }

    /** Igual que mostrarError, pero para avisos informativos (sin encabezado). */
    static void mostrarInfo(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION, mensaje);
        alerta.setHeaderText(null);
        aplicarTema(alerta);
        alerta.showAndWait();
    }
}
