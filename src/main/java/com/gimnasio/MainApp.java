package com.gimnasio;

import com.gimnasio.controlador.DialogoLicencia;
import com.gimnasio.controlador.VentanaPrincipal;
import com.gimnasio.servicio.LicenciaServicio;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Punto de entrada de la aplicación de escritorio.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stagePrincipal) throws Exception {
        // Se guarda la referencia a la ventana principal antes que nada,
        // para que cualquier diálogo o ventana secundaria que se abra de
        // acá en más (incluido el de licencia, un par de líneas más abajo)
        // ya la pueda usar como "dueña" (initOwner) — ver VentanaPrincipal.
        VentanaPrincipal.establecer(stagePrincipal);

        // Antes de mostrar nada del programa en sí, comprobar que este
        // equipo tiene una licencia válida instalada (ver LicenciaServicio
        // y DialogoLicencia). Si el diálogo se cierra sin activarla, el
        // programa no llega a abrir la ventana principal.
        if (!new LicenciaServicio().estaLicenciado() && !DialogoLicencia.pedirLicencia()) {
            Platform.exit();
            return;
        }

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main-shell.fxml"));
        Parent raiz = loader.load();

        Scene escena = new Scene(raiz, 1100, 700);
        escena.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());

        stagePrincipal.getIcons().add(new Image(getClass().getResourceAsStream("/img/icono.png")));
        stagePrincipal.setTitle("Gimnasio");
        stagePrincipal.setScene(escena);
        stagePrincipal.setMinWidth(900);
        stagePrincipal.setMinHeight(600);
        stagePrincipal.centerOnScreen();
        stagePrincipal.setMaximized(true);
        stagePrincipal.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
