package com.gimnasio.controlador;

import com.gimnasio.modelo.Fechas;
import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.Pago;
import com.gimnasio.servicio.SocioServicio;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.List;

/**
 * Vista de solo lectura de un cliente: sus datos y su historial de pagos,
 * sin ningún control editable. Se abre con doble clic (o "Ver ficha") desde
 * el listado; para modificar algo hay que usar los botones "Actualizar
 * datos" o "Registrar pago" de esa misma pantalla.
 */
public class FichaClienteVistaController {

    @FXML private Label lblTitulo;
    @FXML private Label lblNombre;
    @FXML private Label lblApellido;
    @FXML private Label lblDni;
    @FXML private Label lblTelefono;
    @FXML private Label lblEmail;
    @FXML private Label lblFechaAlta;
    @FXML private Label lblPlan;
    @FXML private Label lblEstado;
    @FXML private Button btnCerrar;

    @FXML private TableView<Pago> tablaPagos;
    @FXML private TableColumn<Pago, String> colFechaPago;
    @FXML private TableColumn<Pago, String> colPlan;
    @FXML private TableColumn<Pago, String> colMonto;
    @FXML private TableColumn<Pago, String> colVencimiento;
    @FXML private TableColumn<Pago, String> colMetodo;

    private final SocioServicio socioServicio = new SocioServicio();
    // 07/09/2026: ya no es la fuente principal (ver el mismo campo en
    // RegistrarPagoController) — solo respaldo para pagos viejos sin
    // plan_nombre guardado.
    private java.util.Map<Integer, String> nombresDePlanes = java.util.Map.of();

    @FXML
    public void initialize() {
        colFechaPago.setCellValueFactory(d -> new SimpleStringProperty(Fechas.formatear(d.getValue().getFechaPago())));
        colPlan.setCellValueFactory(d -> {
            String nombreGuardado = d.getValue().getPlanNombre();
            String nombre = (nombreGuardado != null && !nombreGuardado.isBlank())
                    ? nombreGuardado
                    : nombresDePlanes.getOrDefault(d.getValue().getPlanId(), "—");
            return new SimpleStringProperty(nombre);
        });
        colMonto.setCellValueFactory(d -> new SimpleStringProperty(Moneda.formatear(d.getValue().getMonto())));
        colVencimiento.setCellValueFactory(d -> new SimpleStringProperty(Fechas.formatear(d.getValue().getFechaVencimiento())));
        colMetodo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMetodoPago()));
    }

    /** Llamado justo después de cargar el FXML, con el cliente a mostrar. */
    public void inicializarCon(int socioId) {
        try {
            socioServicio.obtenerSocio(socioId).ifPresent(socio -> {
                lblTitulo.setText("Ficha de " + socio.getNombreCompleto());
                lblNombre.setText(socio.getNombre());
                lblApellido.setText(socio.getApellido());
                lblDni.setText(vacioSiNulo(socio.getDni()));
                lblTelefono.setText(vacioSiNulo(socio.getTelefono()));
                lblEmail.setText(vacioSiNulo(socio.getEmail()));
                lblFechaAlta.setText(Fechas.formatear(socio.getFechaAlta()));
                lblEstado.setText(socio.getEstado());
                try {
                    List<com.gimnasio.modelo.Plan> planes = socioServicio.listarPlanes();
                    nombresDePlanes = planes.stream()
                            .collect(java.util.stream.Collectors.toMap(
                                    com.gimnasio.modelo.Plan::getId, com.gimnasio.modelo.Plan::getNombre));
                    planes.stream()
                            .filter(p -> p.getId() == socio.getPlanId())
                            .findFirst()
                            .ifPresentOrElse(
                                    p -> lblPlan.setText(p.getNombre()),
                                    () -> lblPlan.setText("—"));
                } catch (SQLException e) {
                    lblPlan.setText("—");
                }
            });
            List<Pago> pagos = socioServicio.historialDePagos(socioId);
            tablaPagos.setItems(FXCollections.observableArrayList(pagos));
        } catch (SQLException e) {
            mostrarError("No se pudo cargar el cliente: " + e.getMessage());
        }
    }

    private static String vacioSiNulo(String texto) {
        return (texto == null || texto.isBlank()) ? "—" : texto;
    }

    @FXML
    public void cerrar() {
        ((Stage) btnCerrar.getScene().getWindow()).close();
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Ocurrió un error", mensaje);
    }
}
