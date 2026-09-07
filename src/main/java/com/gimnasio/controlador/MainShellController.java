package com.gimnasio.controlador;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;

/**
 * Ventana principal: un menú lateral fijo y un área central donde se
 * intercambian las distintas pantallas (dashboard, socios, alertas, reportes).
 *
 * Dashboard y Reportes son secciones reservadas al dueño: la primera vez
 * que se intentan abrir en cada arranque del programa piden su contraseña
 * (ver DialogoAcceso / SesionDueno). Clientes y Alertas quedan libres para
 * cualquier empleado, así que la app arranca mostrando Clientes en vez de
 * Dashboard.
 */
public class MainShellController {

    private static final String CLASE_ACTIVO = "nav-boton-activo";

    @FXML private StackPane contenido;

    @FXML private Button btnDashboard;
    @FXML private Button btnSocios;
    @FXML private Button btnAlertas;
    @FXML private Button btnReportes;
    @FXML private Button btnConfiguracion;

    @FXML
    public void initialize() {
        mostrarSocios();
    }

    @FXML
    public void mostrarDashboard() {
        abrirSeccionDeDueno("dashboard.fxml", btnDashboard);
    }

    @FXML
    public void mostrarSocios() {
        cargarVista("socios.fxml", btnSocios);
    }

    @FXML
    public void mostrarAlertas() {
        cargarVista("alertas.fxml", btnAlertas);
    }

    @FXML
    public void mostrarReportes() {
        abrirSeccionDeDueno("reportes.fxml", btnReportes);
    }

    /**
     * 07/09/2026: Configuración es sección del dueño, igual que Dashboard
     * y Reportes — agrupa "Cambiar contraseña" (antes vivía suelto en
     * Reportes) y, a futuro, otros ajustes generales.
     */
    @FXML
    public void mostrarConfiguracion() {
        abrirSeccionDeDueno("configuracion.fxml", btnConfiguracion);
    }

    /**
     * Dashboard y Reportes piden la contraseña del dueño antes de abrirse,
     * salvo que ya se haya validado una vez en esta sesión de uso del
     * programa. Si se cancela el diálogo o la contraseña es incorrecta, no
     * navega: se queda en la pantalla que estaba mostrando.
     */
    private void abrirSeccionDeDueno(String nombreFxml, Button botonActivo) {
        if (!SesionDueno.estaAutenticado() && !DialogoAcceso.pedirAcceso()) {
            return;
        }
        cargarVista(nombreFxml, botonActivo);
    }

    private void cargarVista(String nombreFxml, Button botonActivo) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + nombreFxml));
            Parent vista = loader.load();
            contenido.getChildren().setAll(vista);
            marcarActivo(botonActivo);
        } catch (IOException e) {
            mostrarError("No se pudo abrir la pantalla: " + e.getMessage());
        }
    }

    /** Resalta en el menú lateral cuál es la pantalla actual. */
    private void marcarActivo(Button botonActivo) {
        for (Button boton : new Button[]{btnDashboard, btnSocios, btnAlertas, btnReportes, btnConfiguracion}) {
            boton.getStyleClass().remove(CLASE_ACTIVO);
        }
        botonActivo.getStyleClass().add(CLASE_ACTIVO);
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Ocurrió un error", mensaje);
    }
}
