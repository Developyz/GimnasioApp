package com.gimnasio.controlador;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.image.Image;
import javafx.scene.layout.Region;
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
        aplicarDueno(dialogo);
        aplicarIcono(dialogo);
        arreglarAnchoBotones(dialogo);
    }

    /**
     * Declara la ventana principal como "dueña" de este diálogo (mismo
     * arreglo que crearVentanaModal en SociosController, 30/08/2026): sin
     * esto, Windows trata al diálogo como una ventana suelta en vez de
     * hija de la principal, y como la principal arranca maximizada, el
     * cambio de foco al abrir el diálogo se notaba como un saltito chico
     * en lo que estuviera mostrando en ese momento. Solo se puede llamar
     * una vez por diálogo y antes de mostrarlo, así que tiene que ir
     * temprano acá adentro de aplicarTema().
     */
    private static void aplicarDueno(Dialog<?> dialogo) {
        // 31/08/2026: hace falta además que la ventana principal YA tenga
        // una Scene asignada (initOwner lo exige por dentro). Normalmente
        // la tiene, pero si algo falla muy temprano —por ejemplo un error
        // de base de datos mientras se carga la primera pantalla, antes de
        // que MainApp llegue a hacer setScene()— llamar a initOwner en ese
        // momento tira una NullPointerException que tapa el error real. Acá
        // se lo salta en ese caso puntual: el diálogo se muestra igual,
        // simplemente sin quedar asociado como hijo de la ventana principal.
        Stage principal = VentanaPrincipal.obtener();
        if (principal != null && principal.getScene() != null) {
            dialogo.initOwner(principal);
        }
    }

    private static void aplicarIcono(Dialog<?> dialogo) {
        Window ventana = dialogo.getDialogPane().getScene().getWindow();
        if (ventana instanceof Stage) {
            ((Stage) ventana).getIcons().add(
                    new Image(Dialogos.class.getResourceAsStream("/img/icono.png")));
        }
    }

    /**
     * Bug encontrado el 30/08/2026: los botones "Aceptar"/"Cancelar" de los
     * Alert/Dialog salían recortados con puntos suspensivos ("Acep..."),
     * aunque el diálogo tuviera lugar de sobra. Dos intentos anteriores
     * (sacar el botón del ancho "uniforme" del ButtonBar, y pedirle que su
     * ancho mínimo sea su ancho preferido) no alcanzaron — algo en el
     * cálculo interno de JavaFX seguía subestimando cuánto necesita el
     * texto en español. Esta versión no depende de ese cálculo: le pone a
     * cada botón un ancho mínimo en píxeles, calculado a mano a partir de
     * la cantidad de letras del texto, así el resultado no puede quedar
     * más angosto que lo que el texto necesita, pase lo que pase con la
     * cuenta interna de JavaFX.
     */
    private static void arreglarAnchoBotones(Dialog<?> dialogo) {
        for (ButtonType tipo : dialogo.getDialogPane().getButtonTypes()) {
            Node nodo = dialogo.getDialogPane().lookupButton(tipo);
            if (nodo instanceof Button boton) {
                ButtonBar.setButtonUniformSize(boton, false);
                String texto = boton.getText() != null ? boton.getText() : "";
                double anchoMinimo = Math.max(90, texto.length() * 9.0 + 40);
                boton.setMinWidth(anchoMinimo);
            }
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
