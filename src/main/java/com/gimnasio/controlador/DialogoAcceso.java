package com.gimnasio.controlador;

import com.gimnasio.servicio.AutenticacionServicio;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Pide la contraseña del dueño antes de dejar entrar a una sección
 * reservada (Dashboard, Reportes). La primera vez que se abre cualquiera
 * de esas secciones —no hay contraseña configurada todavía— en vez de
 * pedirla la hace crear.
 *
 * El encabezado (ícono + título en dos niveles) y los campos se arman a
 * mano en vez de usar headerText/GridPane porque así se puede diferenciar
 * el título de la explicación (uno en amarillo negrita, el otro en gris) y
 * poner la etiqueta arriba del campo en vez de al costado. La barra de
 * título de la ventana en sí sigue siendo la nativa de Windows —eso no se
 * tocó—, esto es solo el contenido de adentro del diálogo.
 */
final class DialogoAcceso {

    private static final AutenticacionServicio autenticacionServicio = new AutenticacionServicio();

    private DialogoAcceso() {
    }

    /**
     * Devuelve true si, al terminar esta llamada, el usuario queda
     * autenticado como dueño para el resto de esta sesión de uso del
     * programa (SesionDueno.marcarAutenticado() ya se llamó). false si
     * canceló, se equivocó de contraseña, o hubo un error.
     */
    static boolean pedirAcceso() {
        try {
            if (!autenticacionServicio.tieneCredencialConfigurada()) {
                return pedirCrearPassword();
            }
            return pedirPasswordExistente();
        } catch (SQLException e) {
            mostrarError("No se pudo verificar el acceso: " + e.getMessage());
            return false;
        }
    }

    private static boolean pedirCrearPassword() throws SQLException {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Configurar acceso del dueño");
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Dialogos.aplicarTema(dialogo);
        dialogo.getDialogPane().setMinWidth(440);
        dialogo.getDialogPane().setHeader(crearEncabezado(
                "Es la primera vez que se abre esta sección",
                "Elegí la contraseña que vas a usar de ahora en más para entrar acá."));

        PasswordField txtPassword = new PasswordField();
        txtPassword.setPromptText("Contraseña nueva");
        txtPassword.getStyleClass().add("campo-acceso");
        PasswordField txtConfirmar = new PasswordField();
        txtConfirmar.setPromptText("Repetila");
        txtConfirmar.getStyleClass().add("campo-acceso");

        VBox contenido = new VBox(14,
                crearGrupoCampo("CONTRASEÑA", txtPassword),
                crearGrupoCampo("REPETIR", txtConfirmar));
        contenido.setPadding(new Insets(18, 22, 6, 22));
        dialogo.getDialogPane().setContent(contenido);
        dialogo.setOnShown(e -> EsquinasNativas.sacarEsquinasRedondeadas(dialogo));

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != ButtonType.OK) {
            return false;
        }

        String password = txtPassword.getText();
        if (password == null || password.isBlank() || password.length() < 4) {
            mostrarError("La contraseña tiene que tener al menos 4 caracteres.");
            return false;
        }
        if (!password.equals(txtConfirmar.getText())) {
            mostrarError("Las dos contraseñas no coinciden.");
            return false;
        }

        autenticacionServicio.configurarPassword(password);
        SesionDueno.marcarAutenticado();
        mostrarInfo("Contraseña creada. De ahora en más, esta sección la va a pedir cada vez que se abra el programa.");
        return true;
    }

    private static boolean pedirPasswordExistente() throws SQLException {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Acceso restringido");
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Dialogos.aplicarTema(dialogo);
        dialogo.getDialogPane().setMinWidth(440);
        dialogo.getDialogPane().setHeader(crearEncabezado(
                "Esta sección es solo para el dueño",
                "Ingresá la contraseña para continuar."));

        PasswordField txtPassword = new PasswordField();
        txtPassword.setPromptText("Contraseña");
        txtPassword.getStyleClass().add("campo-acceso");

        VBox contenido = new VBox(crearGrupoCampo("CONTRASEÑA", txtPassword));
        contenido.setPadding(new Insets(18, 22, 6, 22));
        dialogo.getDialogPane().setContent(contenido);

        // Que apretar Enter en el campo confirme el diálogo, como si se
        // hiciera clic en OK, para no obligar a usar el mouse.
        Button botonOk = (Button) dialogo.getDialogPane().lookupButton(ButtonType.OK);
        txtPassword.setOnAction(e -> botonOk.fire());
        dialogo.setOnShown(e -> {
            EsquinasNativas.sacarEsquinasRedondeadas(dialogo);
            txtPassword.requestFocus();
        });

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != ButtonType.OK) {
            return false;
        }

        if (autenticacionServicio.validarPassword(txtPassword.getText())) {
            SesionDueno.marcarAutenticado();
            return true;
        }
        mostrarError("Contraseña incorrecta.");
        return false;
    }

    /**
     * Arma el encabezado de estos diálogos: un ícono de candado sobre fondo
     * oscuro y, al lado, el título en amarillo negrita con la explicación
     * debajo en gris. Reemplaza el headerText de una sola línea que usa
     * JavaFX por defecto, que no permite diferenciar título de explicación.
     */
    private static Node crearEncabezado(String titulo, String subtitulo) {
        Label icono = new Label("🔒");
        StackPane iconoFondo = new StackPane(icono);
        iconoFondo.getStyleClass().add("dialogo-encabezado-icono");

        Label tituloLabel = new Label(titulo);
        tituloLabel.getStyleClass().add("dialogo-encabezado-titulo");
        tituloLabel.setMaxWidth(370);

        Label subtituloLabel = new Label(subtitulo);
        subtituloLabel.getStyleClass().add("dialogo-encabezado-subtitulo");
        subtituloLabel.setMaxWidth(370);

        VBox textos = new VBox(3, tituloLabel, subtituloLabel);

        HBox encabezado = new HBox(iconoFondo, textos);
        encabezado.getStyleClass().add("dialogo-encabezado");
        return encabezado;
    }

    /** Etiqueta chica arriba de un campo (ej. "CONTRASEÑA"), en columna. */
    private static VBox crearGrupoCampo(String etiquetaTexto, Control campo) {
        Label etiqueta = new Label(etiquetaTexto);
        etiqueta.getStyleClass().add("campo-etiqueta");
        return new VBox(7, etiqueta, campo);
    }

    private static void mostrarInfo(String mensaje) {
        Dialogos.mostrarInfo(mensaje);
    }

    private static void mostrarError(String mensaje) {
        Dialogos.mostrarError("Revisá los datos", mensaje);
    }
}
