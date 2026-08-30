package com.gimnasio.controlador;

import com.gimnasio.modelo.EstadoCuota;
import com.gimnasio.modelo.Fechas;
import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.SocioConEstado;
import com.gimnasio.servicio.ReporteServicio;
import com.gimnasio.servicio.SocioServicio;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.sql.SQLException;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class DashboardController {

    @FXML private Label lblSociosActivos;
    @FXML private Label lblSociosInactivos;
    @FXML private Label lblPorVencer;
    @FXML private Label lblIngresosMesAnterior;
    @FXML private Label lblIngresosMesActual;

    @FXML private TableView<SocioConEstado> tablaProximos;
    @FXML private TableColumn<SocioConEstado, String> colNombre;
    @FXML private TableColumn<SocioConEstado, String> colPlan;
    @FXML private TableColumn<SocioConEstado, String> colVencimiento;
    @FXML private TableColumn<SocioConEstado, EstadoCuota> colEstado;

    private final SocioServicio socioServicio = new SocioServicio();
    private final ReporteServicio reporteServicio = new ReporteServicio();

    @FXML
    public void initialize() {
        colNombre.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().getSocio().getNombreCompleto()));
        colPlan.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().getPlan() != null ? d.getValue().getPlan().getNombre() : "—"));
        colVencimiento.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().getProximoVencimiento() != null ? Fechas.formatear(d.getValue().getProximoVencimiento()) : "—"));
        colEstado.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getEstado()));
        colEstado.setCellFactory(col -> new CeldaEstado<>());

        cargarDatos();
    }

    private void cargarDatos() {
        try {
            List<SocioConEstado> todos = socioServicio.listarSociosConEstado();

            long activos = todos.stream()
                    .filter(s -> "activo".equalsIgnoreCase(s.getSocio().getEstado()))
                    .count();
            long porVencer = todos.stream()
                    .filter(s -> s.getEstado() == EstadoCuota.POR_VENCER)
                    .count();

            lblSociosActivos.setText(String.valueOf(activos));
            lblSociosInactivos.setText(String.valueOf(reporteServicio.contarSociosInactivos()));
            lblPorVencer.setText(String.valueOf(porVencer));
            // Se saca la clase antes de decidir si hace falta ponerla de nuevo,
            // para no ir acumulándola si cargarDatos() se llega a llamar
            // más de una vez (ej. un futuro botón de "actualizar").
            lblPorVencer.getStyleClass().remove("texto-alerta-por-vencer");
            if (porVencer > 0) {
                lblPorVencer.getStyleClass().add("texto-alerta-por-vencer");
            }

            // 31/08/2026: "Ingresos mes anterior" se muda acá desde Reportes
            // (junto con "Clientes inactivos" arriba), así el Panel de
            // control concentra todos los números del sistema y Reportes
            // queda solo con exportar/informes/copia de seguridad.
            YearMonth mesActual = YearMonth.now();
            lblIngresosMesActual.setText(Moneda.formatear(reporteServicio.ingresosDelMes(mesActual)));
            lblIngresosMesAnterior.setText(Moneda.formatear(reporteServicio.ingresosDelMes(mesActual.minusMonths(1))));

            List<SocioConEstado> proximos = todos.stream()
                    .filter(s -> s.getEstado() == EstadoCuota.POR_VENCER || s.getEstado() == EstadoCuota.VENCIDO)
                    .sorted(Comparator.comparing(SocioConEstado::getProximoVencimiento,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .limit(8)
                    .collect(Collectors.toList());

            tablaProximos.setItems(FXCollections.observableArrayList(proximos));
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los datos del panel de control: " + e.getMessage());
        }
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Ocurrió un error", mensaje);
    }
}
