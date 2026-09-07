package com.gimnasio;

import com.gimnasio.controlador.DialogoLicencia;
import com.gimnasio.controlador.VentanaPrincipal;
import com.gimnasio.servicio.InstanciaUnicaServicio;
import com.gimnasio.servicio.LicenciaServicio;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Punto de entrada de la aplicación de escritorio.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stagePrincipal) throws Exception {
        // 07/09/2026: antes que nada (ni siquiera la licencia todavía),
        // comprobar que no haya ya otra copia del programa abierta en esta
        // misma computadora — ver InstanciaUnicaServicio.
        if (!InstanciaUnicaServicio.adquirir()) {
            Alert aviso = new Alert(Alert.AlertType.INFORMATION,
                    "El programa ya está abierto en esta computadora.\n\n"
                            + "Revisá la barra de tareas — es probable que ya tengas una ventana "
                            + "abierta detrás de otra.");
            aviso.setHeaderText("Gimnasio ya está en uso");
            aviso.showAndWait();
            Platform.exit();
            return;
        }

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

        // Antes: stagePrincipal.setMaximized(true). Se cambió (30/08/2026,
        // segundo intento contra el "saltito") porque el estado "maximizado"
        // nativo de Windows es justamente lo que Windows recalcula cada vez
        // que el foco pasa a una ventana hija (ver VentanaPrincipal) — con
        // initOwner puesto, el salto fue menos notorio pero no desapareció.
        // Ocupar directamente el área visible de la pantalla (sin pasar por
        // "maximizado") se ve idéntico para quien usa el programa, pero
        // evita ese recálculo por completo porque Windows nunca entra en
        // ese estado. Si el instalador se llega a probar en una compu con
        // más de un monitor, revisar que Screen.getPrimary() siga siendo
        // el monitor correcto.
        Rectangle2D areaVisible = Screen.getPrimary().getVisualBounds();
        stagePrincipal.setX(areaVisible.getMinX());
        stagePrincipal.setY(areaVisible.getMinY());
        stagePrincipal.setWidth(areaVisible.getWidth());
        stagePrincipal.setHeight(areaVisible.getHeight());
        stagePrincipal.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
