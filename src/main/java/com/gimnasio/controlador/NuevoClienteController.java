package com.gimnasio.controlador;

import com.gimnasio.modelo.Plan;
import com.gimnasio.modelo.Socio;
import com.gimnasio.servicio.SocioServicio;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Pantalla de alta de un cliente nuevo, junto con el registro obligatorio
 * de su primera cuota (sin un primer pago no hay vencimiento que calcular).
 * Se abre como ventana modal desde el listado de clientes.
 *
 * A diferencia de un cliente ya existente, acá los datos personales y el
 * primer pago van juntos en una sola pantalla porque son un solo paso de
 * negocio (el alta); para un cliente existente, "Actualizar datos" y
 * "Registrar pago" son pantallas separadas (ActualizarClienteController y
 * RegistrarPagoController).
 */
public class NuevoClienteController {

    @FXML private TextField txtNombre;
    @FXML private TextField txtApellido;
    @FXML private TextField txtDni;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtEmail;
    @FXML private DatePicker dpFechaAlta;
    @FXML private ComboBox<Plan> cbPlan;
    @FXML private ComboBox<String> cbEstado;
    @FXML private TextField txtMontoPago;
    @FXML private Spinner<Integer> spMeses;
    @FXML private ComboBox<String> cbMetodoPago;
    @FXML private Button btnGuardar;

    private final SocioServicio socioServicio = new SocioServicio();

    @FXML
    public void initialize() {
        cbEstado.setItems(FXCollections.observableArrayList("activo", "inactivo"));
        cbEstado.setValue("activo");
        cbMetodoPago.setItems(FXCollections.observableArrayList("Efectivo", "Transferencia", "Tarjeta"));
        cbMetodoPago.setValue("Efectivo");
        dpFechaAlta.setValue(LocalDate.now());
        CalendarioRapido.habilitar(dpFechaAlta);
        PagoUtil.aplicarFormatoDeMiles(txtMontoPago);

        spMeses.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 24, 1));
        // Los Spinner editables de JavaFX no siempre "confirman" lo que se
        // tipeó a mano si el usuario hace clic en otro lado en vez de
        // apretar Enter; esto fuerza esa confirmación al perder el foco.
        spMeses.focusedProperty().addListener((obs, teniaFoco, tieneFoco) -> {
            if (!tieneFoco) {
                spMeses.increment(0);
            }
        });

        try {
            // 07/09/2026: solo planes activos — uno recién inactivado no
            // tiene sentido ofrecérselo a un cliente que recién se da de alta.
            cbPlan.setItems(FXCollections.observableArrayList(socioServicio.listarPlanesActivos()));
            // El plan de 100.000 es el más común, así que arranca
            // seleccionado; si es otro, se elige manualmente.
            cbPlan.getItems().stream()
                    .filter(p -> p.getPrecio() != null && p.getPrecio().compareTo(PagoUtil.MONTO_MINIMO) == 0)
                    .findFirst()
                    .ifPresent(cbPlan::setValue);
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los planes: " + e.getMessage());
        }
    }

    @FXML
    public void guardar() {
        if (!validarFormulario()) {
            return;
        }
        BigDecimal monto = PagoUtil.parsear(txtMontoPago.getText(), this::mostrarError);
        if (monto == null) {
            return;
        }
        int meses = spMeses.getValue();
        if (!PagoUtil.confirmarSiNoCoincideConPlan(cbPlan.getValue(), monto, meses)) {
            return;
        }

        Socio socio = new Socio();
        socio.setNombre(txtNombre.getText().trim());
        socio.setApellido(txtApellido.getText().trim());
        socio.setDni(txtDni.getText().trim());
        socio.setTelefono(txtTelefono.getText().trim());
        socio.setEmail(txtEmail.getText().trim());
        socio.setFechaAlta(dpFechaAlta.getValue());
        socio.setPlanId(cbPlan.getValue().getId());
        socio.setEstado(cbEstado.getValue());

        try {
            socioServicio.registrarAltaConPrimerPago(socio, monto, cbMetodoPago.getValue(), meses);
            mostrarInfo("Cliente registrado correctamente.");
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
