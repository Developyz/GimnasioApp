package com.gimnasio.controlador;

import com.gimnasio.servicio.ExportacionServicio;
import com.gimnasio.servicio.ReporteServicio;
import com.gimnasio.servicio.RespaldoServicio;
import com.gimnasio.servicio.SocioServicio;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * 31/08/2026: esta pantalla ya no muestra tarjetas de números (ingresos,
 * clientes activos/inactivos) — esos se mudaron al Panel de control, que
 * ahora concentra todos los números del sistema. Reportes queda solo con
 * exportar/informes/copia de seguridad. Los datos de ingresos y clientes
 * siguen calculándose acá en initialize() porque el PDF de "Reporte
 * mensual" los sigue necesitando.
 */
public class ReportesController {

    @FXML private VBox raiz;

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
    private YearMonth mesActual;

    @FXML
    public void initialize() {
        try {
            mesActual = YearMonth.now();
            ingresosMesActual = reporteServicio.ingresosDelMes(mesActual);
            ingresosMesAnterior = reporteServicio.ingresosDelMes(mesActual.minusMonths(1));
            sociosActivos = reporteServicio.contarSociosActivos();
            sociosInactivos = reporteServicio.contarSociosInactivos();
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los reportes: " + e.getMessage());
        }
    }

    // 07/09/2026: "Cambiar contraseña del dueño" se mudó a su propia
    // pantalla de Configuración (ver ConfiguracionController) — antes
    // vivía acá como un link suelto en el encabezado.

    @FXML
    public void exportarPdf() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar reporte mensual");
        selector.setInitialFileName("reporte-mensual.pdf");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"));

        File destino = selector.showSaveDialog(raiz.getScene().getWindow());
        if (destino == null) {
            return;
        }

        try {
            exportacionServicio.exportarReportePdf(
                    mesActual, ingresosMesActual, ingresosMesAnterior, sociosActivos, sociosInactivos, destino);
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

        File destino = selector.showSaveDialog(raiz.getScene().getWindow());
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

        File destino = selector.showSaveDialog(raiz.getScene().getWindow());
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

        File origen = selector.showOpenDialog(raiz.getScene().getWindow());
        if (origen == null) {
            return;
        }

        // 07/09/2026: RespaldoServicio ahora valida el archivo elegido y
        // guarda automáticamente una copia de la base actual antes de
        // reemplazarla (ver RespaldoServicio.restaurarCopia) — el texto se
        // actualizó para contarlo.
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "Esto va a reemplazar TODOS los datos actuales (clientes, pagos, planes) "
                        + "por los que están en el archivo elegido:\n" + origen.getName()
                        + "\n\nAntes de reemplazar se guarda automáticamente una copia de tus datos "
                        + "actuales (por si este no es el archivo correcto). Lo que haya cargado ahora "
                        + "que no esté en esa copia se pierde. ¿Continuar?",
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
