package com.gimnasio.controlador;

import com.gimnasio.modelo.EstadoCuota;
import com.gimnasio.modelo.Fechas;
import com.gimnasio.modelo.SocioConEstado;
import com.gimnasio.servicio.SocioServicio;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AlertasController {

    @FXML private TableView<SocioConEstado> tabla;
    @FXML private TableColumn<SocioConEstado, String> colNombre;
    @FXML private TableColumn<SocioConEstado, String> colTelefono;
    @FXML private TableColumn<SocioConEstado, String> colPlan;
    @FXML private TableColumn<SocioConEstado, String> colVencimiento;
    @FXML private TableColumn<SocioConEstado, EstadoCuota> colEstado;

    private final SocioServicio socioServicio = new SocioServicio();

    @FXML
    public void initialize() {
        colNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSocio().getNombreCompleto()));
        colTelefono.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getSocio().getTelefono() != null ? d.getValue().getSocio().getTelefono() : "—"));
        colPlan.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getPlan() != null ? d.getValue().getPlan().getNombre() : "—"));
        colVencimiento.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getProximoVencimiento() != null ? Fechas.formatear(d.getValue().getProximoVencimiento()) : "—"));
        colEstado.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getEstado()));
        colEstado.setCellFactory(col -> new CeldaEstado<>());

        cargarAlertas();
    }

    private void cargarAlertas() {
        try {
            List<SocioConEstado> alertas = socioServicio.listarAlertas().stream()
                    .sorted(Comparator.comparing(SocioConEstado::getProximoVencimiento,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList());
            tabla.setItems(FXCollections.observableArrayList(alertas));
        } catch (SQLException e) {
            Dialogos.mostrarError("Ocurrió un error", "No se pudieron cargar las alertas: " + e.getMessage());
        }
    }
}
