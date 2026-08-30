package com.gimnasio.controlador;

import com.gimnasio.modelo.Moneda;
import com.gimnasio.servicio.ExportacionServicio;
import com.gimnasio.servicio.ReporteServicio;
import com.gimnasio.servicio.RespaldoServicio;
import com.gimnasio.servicio.SocioServicio;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;

public class ReportesController {

    @FXML private Label lblIngresosActual;
    @FXML private Label lblIngresosAnterior;
    @FXML private Label lblActivos;
    @FXML private Label lblInactivos;

    private final ReporteServicio reporteServicio = new ReporteServicio();
    private final ExportacionServicio exportacionServicio = new ExportacionServicio();
    private final RespaldoServicio respaldoServicio = new RespaldoServicio();
    private final SocioServicio socioServicio = new SocioServicio();

    // Se guardan los valores "crudos" (no el texto ya formateado) para poder
    // reusarlos al exportar el PDF sin volver a consultar la base.
    private BigDecimal ingresosMesActual;
    private BigDecimal ingresosMesAnterior;
    private long sociosActivos;
    private long sociosInactivos;

    @FXML
    public void initialize() {
        try {
            YearMonth mesActual = YearMonth.now();
            ingresosMesActual = reporteServicio.ingresosDelMes(mesActual);
            ingresosMesAnterior = reporteServicio.ingresosDelMes(mesActual.minusMonths(1));
            sociosActivos = reporteServicio.contarSociosActivos();
            sociosInactivos = reporteServicio.contarSociosInactivos();

            lblIngresosActual.setText(Moneda.formatear(ingresosMesActual));
            lblIngresosAnterior.setText(Moneda.formatear(ingresosMesAnterior));
            lblActivos.setText(String.valueOf(sociosActivos));
            lblInactivos.setText(String.valueOf(sociosInactivos));
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los reportes: " + e.getMessage());
        }
    }

    @FXML
    public void exportarPdf() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar reporte mensual");
        selector.setInitialFileName("reporte-mensual.pdf");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));

        File destino = selector.showSaveDialog(lblIngresosActual.getScene().getWindow());
        if (destino == null) {
            return;
        }

        try {
            exportacionServicio.exportarReportePdf(
                    ingresosMesActual, ingresosMesAnterior, sociosActivos, sociosInactivos, destino);
            mostrarInfo("Reporte exportado a:\n" + destino.getAbsolutePath());
        } catch (IOException e) {
            mostrarError("No se pudo exportar el reporte: " + e.getMessage());
        }
    }

    /**
     * Antes este botón vivía en la pantalla de Clientes, libre para
     * cualquier empleado; se movió acá (30/08/2026) porque el listado
     * incluye datos personales de todos los socios (C.I., teléfono,
     * email), así que solo tiene sentido que quede detrás de la
     * contraseña del dueño, junto con el resto de las exportaciones.
     */
    @FXML
    public void exportarExcel() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar listado de clientes");
        selector.setInitialFileName("clientes.xlsx");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));

        File destino = selector.showSaveDialog(lblIngresosActual.getScene().getWindow());
        if (destino == null) {
            return;
        }

        try {
            exportacionServicio.exportarSociosExcel(socioServicio.listarSociosConEstado(), destino);
            mostrarInfo("Listado exportado a:\n" + destino.getAbsolutePath());
        } catch (IOException | SQLException e) {
            mostrarError("No se pudo exportar el listado: " + e.getMessage());
        }
    }

    @FXML
    public void hacerRespaldo() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar copia de seguridad");
        selector.setInitialFileName("gimnasio-backup-" + LocalDate.now() + ".db");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Base de datos (*.db)", "*.db"));

        File destino = selector.showSaveDialog(lblIngresosActual.getScene().getWindow());
        if (destino == null) {
            return;
        }

        try {
            respaldoServicio.hacerCopia(destino);
            mostrarInfo("Copia de seguridad guardada en:\n" + destino.getAbsolutePath()
                    + "\n\nGuardá este archivo en un lugar seguro (un pendrive, la nube, etc.), "
                    + "separado de esta computadora.");
        } catch (IOException e) {
            mostrarError("No se pudo hacer la copia de seguridad: " + e.getMessage());
        }
    }

    @FXML
    public void restaurarRespaldo() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Elegir archivo de copia de seguridad");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Base de datos (*.db)", "*.db"));

        File origen = selector.showOpenDialog(lblIngresosActual.getScene().getWindow());
        if (origen == null) {
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "Esto va a reemplazar TODOS los datos actuales (clientes, pagos, planes) "
                        + "por los que están en el archivo elegido:\n" + origen.getName()
                        + "\n\nLo que haya cargado ahora que no esté en esa copia se pierde, "
                        + "y no se puede deshacer. ¿Continuar?",
                ButtonType.CANCEL, ButtonType.OK);
        confirmacion.setHeaderText("Restaurar copia de seguridad");
        Dialogos.aplicarTema(confirmacion);

        confirmacion.showAndWait().ifPresent(boton -> {
            if (boton == ButtonType.OK) {
                try {
                    respaldoServicio.restaurarCopia(origen);
                    mostrarInfo("Copia restaurada correctamente.\n\n"
                            + "Cerrá y volvé a abrir el programa para ver los datos restaurados.");
                } catch (IOException e) {
                    mostrarError("No se pudo restaurar la copia: " + e.getMessage());
                }
            }
        });
    }

    private void mostrarInfo(String mensaje) {
        Dialogos.mostrarInfo(mensaje);
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Ocurrió un error", mensaje);
    }
}
