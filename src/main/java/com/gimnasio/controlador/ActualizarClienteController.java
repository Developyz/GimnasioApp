package com.gimnasio.controlador;

import com.gimnasio.modelo.Plan;
import com.gimnasio.modelo.Socio;
import com.gimnasio.servicio.SocioServicio;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.SQLException;

/**
 * Edición de los datos personales de un cliente ya existente (nombre, CI,
 * contacto, plan, estado). No toca pagos: para eso está la pantalla de
 * "Registrar pago" aparte (RegistrarPagoController). Separar las dos cosas
 * evita que alguien toque sin querer los datos del cliente cuando lo único
 * que quería era cobrar una cuota, y viceversa.
 */
public class ActualizarClienteController {

    @FXML private Label lblTitulo;
    @FXML private TextField txtNombre;
    @FXML private TextField txtApellido;
    @FXML private TextField txtDni;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtEmail;
    @FXML private DatePicker dpFechaAlta;
    @FXML private ComboBox<Plan> cbPlan;
    @FXML private ComboBox<String> cbEstado;
    @FXML private Button btnGuardar;

    private final SocioServicio socioServicio = new SocioServicio();
    private int socioId;

    @FXML
    public void initialize() {
        cbEstado.setItems(FXCollections.observableArrayList("activo", "inactivo"));
        CalendarioRapido.habilitar(dpFechaAlta);
        try {
            // 07/09/2026: solo planes activos en el combo (ver inicializarCon
            // más abajo para el caso del cliente que ya tenía uno inactivo).
            cbPlan.setItems(FXCollections.observableArrayList(socioServicio.listarPlanesActivos()));
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los planes: " + e.getMessage());
        }
    }

    /** Llamado justo después de cargar el FXML, con el cliente a editar. */
    public void inicializarCon(int socioId) {
        this.socioId = socioId;
        try {
            socioServicio.obtenerSocio(socioId).ifPresent(socio -> {
                lblTitulo.setText("Actualizar datos de " + socio.getNombreCompleto());
                txtNombre.setText(socio.getNombre());
                txtApellido.setText(socio.getApellido());
                txtDni.setText(socio.getDni());
                txtTelefono.setText(socio.getTelefono());
                txtEmail.setText(socio.getEmail());
                dpFechaAlta.setValue(socio.getFechaAlta());
                cbEstado.setValue(socio.getEstado());

                boolean planYaListado = cbPlan.getItems().stream().anyMatch(p -> p.getId() == socio.getPlanId());
                if (!planYaListado) {
                    // 07/09/2026: el combo solo trae planes activos, pero si
                    // este cliente ya tenía asignado un plan que después se
                    // inactivó, tiene que seguir viéndose seleccionado acá —
                    // si no, "Actualizar datos" obligaría a cambiarle el plan
                    // aunque el dueño solo quisiera corregir, por ejemplo, el
                    // teléfono.
                    try {
                        socioServicio.obtenerPlan(socio.getPlanId()).ifPresent(plan -> cbPlan.getItems().add(0, plan));
                    } catch (SQLException e) {
                        mostrarError("No se pudo cargar el plan actual del cliente: " + e.getMessage());
                    }
                }
                cbPlan.getItems().stream()
                        .filter(p -> p.getId() == socio.getPlanId())
                        .findFirst()
                        .ifPresent(cbPlan::setValue);
            });
        } catch (SQLException e) {
            mostrarError("No se pudo cargar el cliente: " + e.getMessage());
        }
    }

    @FXML
    public void guardar() {
        if (!validarFormulario()) {
            return;
        }
        Socio socio = new Socio();
        socio.setId(socioId);
        socio.setNombre(txtNombre.getText().trim());
        socio.setApellido(txtApellido.getText().trim());
        socio.setDni(txtDni.getText().trim());
        socio.setTelefono(txtTelefono.getText().trim());
        socio.setEmail(txtEmail.getText().trim());
        socio.setFechaAlta(dpFechaAlta.getValue());
        socio.setPlanId(cbPlan.getValue().getId());
        socio.setEstado(cbEstado.getValue());

        try {
            socioServicio.actualizarSocio(socio);
            mostrarInfo("Datos actualizados correctamente.");
            cerrar();
        } catch (SQLException e) {
            mostrarError("No se pudo guardar el cliente: " + e.getMessage());
        }
    }

    @FXML
    public void cancelar() {
        cerrar();
    }

    private void cerrar() {
        ((Stage) btnGuardar.getScene().getWindow()).close();
    }

    private boolean validarFormulario() {
        if (txtNombre.getText() == null || txtNombre.getText().isBlank()
                || txtApellido.getText() == null || txtApellido.getText().isBlank()) {
            mostrarError("Nombre y apellido son obligatorios.");
            return false;
        }
        if (cbPlan.getValue() == null) {
            mostrarError("Elegí un plan.");
            return false;
        }
        if (dpFechaAlta.getValue() == null) {
            mostrarError("Elegí la fecha de ingreso.");
            return false;
        }
        if (cbEstado.getValue() == null) {
            mostrarError("Elegí el estado del cliente.");
            return false;
        }
        return true;
    }

    private void mostrarInfo(String mensaje) {
        Dialogos.mostrarInfo(mensaje);
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Revisá el formulario", mensaje);
    }
}
