package com.gimnasio.controlador;

import com.gimnasio.servicio.AutenticacionServicio;
import com.gimnasio.servicio.LicenciaServicio;
import com.gimnasio.servicio.RestablecimientoAccesoServicio;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Pide la contraseña del dueño antes de dejar entrar a una sección
 * reservada (Panel de control, Reportes). La primera vez que se abre
 * cualquiera de esas secciones —no hay contraseña configurada todavía—
 * en vez de pedirla la hace crear.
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
    private static final RestablecimientoAccesoServicio restablecimientoServicio = new RestablecimientoAccesoServicio();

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

    /**
     * Cambiar la contraseña sabiendo la actual (31/08/2026) — a diferencia
     * de pedirAcceso(), esto lo llama a propósito una pantalla ya
     * autenticada (Reportes → "Cambiar contraseña del dueño"), no el
     * guardia de entrada. Pide la contraseña actual para confirmar que es
     * el dueño de verdad, y recién ahí deja elegir una nueva.
     */
    static boolean pedirCambiarPassword() {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Cambiar contraseña");
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Dialogos.aplicarTema(dialogo);
        dialogo.getDialogPane().setMinWidth(440);
        dialogo.getDialogPane().setHeader(crearEncabezado(
                "Cambiar la contraseña del dueño",
                "Ingresá la contraseña actual y después la nueva, dos veces."));

        PasswordField txtActual = new PasswordField();
        txtActual.setPromptText("Contraseña actual");
        txtActual.getStyleClass().add("campo-acceso");
        PasswordField txtNueva = new PasswordField();
        txtNueva.setPromptText("Contraseña nueva");
        txtNueva.getStyleClass().add("campo-acceso");
        PasswordField txtConfirmar = new PasswordField();
        txtConfirmar.setPromptText("Repetila");
        txtConfirmar.getStyleClass().add("campo-acceso");

        VBox contenido = new VBox(14,
                crearGrupoCampo("CONTRASEÑA ACTUAL", txtActual),
                crearGrupoCampo("CONTRASEÑA NUEVA", txtNueva),
                crearGrupoCampo("REPETIR", txtConfirmar));
        contenido.setPadding(new Insets(18, 22, 6, 22));
        dialogo.getDialogPane().setContent(contenido);
        dialogo.setOnShown(e -> {
            EsquinasNativas.sacarEsquinasRedondeadas(dialogo);
            txtActual.requestFocus();
        });

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != ButtonType.OK) {
            return false;
        }

        try {
            if (!autenticacionServicio.validarPassword(txtActual.getText())) {
                mostrarError("La contraseña actual no es correcta.");
                return false;
            }
        } catch (SQLException e) {
            mostrarError("No se pudo verificar la contraseña actual: " + e.getMessage());
            return false;
        }

        String nueva = txtNueva.getText();
        if (nueva == null || nueva.isBlank() || nueva.length() < 4) {
            mostrarError("La contraseña nueva tiene que tener al menos 4 caracteres.");
            return false;
        }
        if (!nueva.equals(txtConfirmar.getText())) {
            mostrarError("Las dos contraseñas nuevas no coinciden.");
            return false;
        }

        try {
            autenticacionServicio.configurarPassword(nueva);
        } catch (SQLException e) {
            mostrarError("No se pudo guardar la contraseña nueva: " + e.getMessage());
            return false;
        }

        mostrarInfo("Contraseña actualizada.");
        return true;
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

        // 31/08/2026: si se olvidó la contraseña, este link lleva al flujo
        // de restablecimiento por código (ver pedirCodigoRestablecimiento())
        // en vez de dejarlo trabado para siempre sin poder entrar. Como
        // Hyperlink no es uno de los ButtonType del diálogo, su acción
        // cierra este diálogo como si se hubiera cancelado y usa esta
        // bandera para que el llamador sepa que hay que seguir con el otro
        // flujo, en vez de simplemente devolver false.
        boolean[] pidioRestablecer = {false};
        Hyperlink lnkOlvide = new Hyperlink("¿Olvidaste tu contraseña?");
        lnkOlvide.getStyleClass().add("enlace-tenue");
        lnkOlvide.setOnAction(e -> {
            pidioRestablecer[0] = true;
            dialogo.setResult(ButtonType.CANCEL);
            dialogo.close();
        });

        VBox contenido = new VBox(10,
                crearGrupoCampo("CONTRASEÑA", txtPassword),
                lnkOlvide);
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

        if (pidioRestablecer[0]) {
            return pedirCodigoRestablecimiento();
        }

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
     * Flujo de "me olvidé la contraseña" (31/08/2026): muestra el ID de
     * este equipo (el mismo que ya usa la licencia, ver LicenciaServicio)
     * para que el cliente me lo pase, y un campo para pegar el código que
     * le devuelvo generado con herramientas-dueno/RestablecerAcceso.java.
     * Si el código es válido para ESTE equipo, borra la contraseña
     * guardada y sigue directo al flujo de crear una nueva — no hace
     * falta que vuelva a abrir la pantalla para que se la pida.
     */
    private static boolean pedirCodigoRestablecimiento() {
        String idEquipo = new LicenciaServicio().idDeEquipo();

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Restablecer contraseña");
        ButtonType botonRestablecer = new ButtonType("Restablecer", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, botonRestablecer);
        Dialogos.aplicarTema(dialogo);
        dialogo.getDialogPane().setMinWidth(440);
        dialogo.getDialogPane().setHeader(crearEncabezado(
                "Pedile un código a quien te instaló el programa",
                "Pasale el ID de equipo de abajo; te va a devolver un código para pegar acá."));

        TextField txtIdEquipo = new TextField(idEquipo);
        txtIdEquipo.setEditable(false);
        txtIdEquipo.getStyleClass().addAll("campo-acceso", "campo-codigo-licencia");
        HBox.setHgrow(txtIdEquipo, Priority.ALWAYS);

        Button botonCopiar = new Button("Copiar");
        botonCopiar.setOnAction(e -> {
            ClipboardContent contenido = new ClipboardContent();
            contenido.putString(idEquipo);
            Clipboard.getSystemClipboard().setContent(contenido);
        });
        HBox filaId = new HBox(8, txtIdEquipo, botonCopiar);

        TextField txtCodigo = new TextField();
        txtCodigo.setPromptText("Código que te pasaron");
        txtCodigo.getStyleClass().add("campo-acceso");

        VBox contenido = new VBox(14,
                crearGrupoCampo("ID DE EQUIPO", filaId),
                crearGrupoCampo("CÓDIGO DE RESTABLECIMIENTO", txtCodigo));
        contenido.setPadding(new Insets(18, 22, 6, 22));
        contenido.setMaxWidth(380);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.setOnShown(e -> EsquinasNativas.sacarEsquinasRedondeadas(dialogo));

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != botonRestablecer) {
            return false;
        }

        if (!restablecimientoServicio.validarCodigo(idEquipo, txtCodigo.getText())) {
            mostrarError("Ese código no es válido para este equipo. Revisá que te lo hayan generado con el ID de arriba.");
            return false;
        }

        try {
            restablecimientoServicio.restablecer();
        } catch (SQLException e) {
            mostrarError("No se pudo restablecer el acceso: " + e.getMessage());
            return false;
        }

        mostrarInfo("Contraseña anterior borrada. Elegí una nueva.");
        try {
            return pedirCrearPassword();
        } catch (SQLException e) {
            mostrarError("No se pudo configurar la contraseña nueva: " + e.getMessage());
            return false;
        }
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

    /** Etiqueta chica arriba de un campo (ej. "CONTRASEÑA"), en columna. Node en vez de Control porque
     * pedirCodigoRestablecimiento() la usa también con un HBox (campo + botón "Copiar"), no solo con un
     * control suelto. */
    private static VBox crearGrupoCampo(String etiquetaTexto, Node campo) {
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
