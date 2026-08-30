package com.gimnasio.controlador;

import com.gimnasio.servicio.LicenciaInvalidaException;
import com.gimnasio.servicio.LicenciaServicio;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.Optional;

/**
 * Pantalla que se muestra al arrancar el programa si esta computadora
 * todavía no tiene una licencia válida instalada (ver LicenciaServicio).
 * Muestra el "ID de equipo" —para pasármelo a mí y que le genere la
 * licencia, ver herramientas-dueno/LEEME-LICENCIAS.md— y deja cargar el
 * archivo .lic que le mando de vuelta.
 *
 * A diferencia de DialogoAcceso, esta pantalla no es opcional: si se
 * cierra sin instalar una licencia válida, MainApp no deja seguir
 * abriendo el programa. Por eso el método es público (MainApp vive en un
 * paquete distinto a controlador) y por eso el botón de activar no cierra
 * el diálogo hasta que la licencia cargada resulta válida.
 */
public final class DialogoLicencia {

    private static final LicenciaServicio licenciaServicio = new LicenciaServicio();

    private DialogoLicencia() {
    }

    /** Devuelve true si, al terminar esta llamada, el equipo queda licenciado. */
    public static boolean pedirLicencia() {
        String idEquipo = licenciaServicio.idDeEquipo();

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Activar el programa");
        ButtonType botonCargar = new ButtonType("Cargar licencia...", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, botonCargar);
        Dialogos.aplicarTema(dialogo);
        dialogo.getDialogPane().setHeader(crearEncabezado(
                "Este equipo todavía no tiene licencia",
                "Pasame el código de abajo y te devuelvo el archivo para activarlo."));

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

        HBox filaCodigo = new HBox(8, txtIdEquipo, botonCopiar);

        VBox contenido = new VBox(14, crearGrupoCampo("ID DE EQUIPO", filaCodigo));
        contenido.setPadding(new Insets(18, 22, 6, 22));
        contenido.setMaxWidth(360);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.setOnShown(e -> EsquinasNativas.sacarEsquinasRedondeadas(dialogo));

        // El botón "Cargar licencia..." no cierra el diálogo por su cuenta:
        // abre el selector de archivos, y si la licencia no resulta válida
        // deja el diálogo abierto de nuevo en vez de cerrarlo con un error
        // silencioso (lo mismo que dejaría al programa sin arrancar).
        Button botonCargarNodo = (Button) dialogo.getDialogPane().lookupButton(botonCargar);
        botonCargarNodo.addEventFilter(ActionEvent.ACTION, evento -> {
            evento.consume();
            if (elegirYCargarArchivo(dialogo)) {
                dialogo.setResult(botonCargar);
                dialogo.close();
            }
        });

        Optional<ButtonType> resultado = dialogo.showAndWait();
        return resultado.isPresent() && resultado.get() == botonCargar && licenciaServicio.estaLicenciado();
    }

    private static boolean elegirYCargarArchivo(Dialog<?> dialogoPadre) {
        FileChooser selector = new FileChooser();
        selector.setTitle("Elegí el archivo de licencia (.lic)");
        selector.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivo de licencia", "*.lic"));
        File archivo = selector.showOpenDialog(dialogoPadre.getDialogPane().getScene().getWindow());
        if (archivo == null) {
            return false;
        }
        try {
            licenciaServicio.instalarLicencia(archivo.toPath());
            mostrarInfo("Licencia activada. El programa ya puede usarse en este equipo.");
            return true;
        } catch (LicenciaInvalidaException e) {
            mostrarError(e.getMessage());
            return false;
        }
    }

    /** Mismo armado que el de DialogoAcceso: ícono sobre fondo oscuro + título/explicación en dos niveles. */
    private static Node crearEncabezado(String titulo, String subtitulo) {
        Label icono = new Label("🔑");
        StackPane iconoFondo = new StackPane(icono);
        iconoFondo.getStyleClass().add("dialogo-encabezado-icono");

        Label tituloLabel = new Label(titulo);
        tituloLabel.getStyleClass().add("dialogo-encabezado-titulo");
        tituloLabel.setMaxWidth(320);

        Label subtituloLabel = new Label(subtitulo);
        subtituloLabel.getStyleClass().add("dialogo-encabezado-subtitulo");
        subtituloLabel.setMaxWidth(320);

        VBox textos = new VBox(3, tituloLabel, subtituloLabel);

        HBox encabezado = new HBox(iconoFondo, textos);
        encabezado.getStyleClass().add("dialogo-encabezado");
        return encabezado;
    }

    private static VBox crearGrupoCampo(String etiquetaTexto, Node campo) {
        Label etiqueta = new Label(etiquetaTexto);
        etiqueta.getStyleClass().add("campo-etiqueta");
        return new VBox(7, etiqueta, campo);
    }

    private static void mostrarInfo(String mensaje) {
        Dialogos.mostrarInfo(mensaje);
    }

    private static void mostrarError(String mensaje) {
        Dialogos.mostrarError("No se pudo activar", mensaje);
    }
}
