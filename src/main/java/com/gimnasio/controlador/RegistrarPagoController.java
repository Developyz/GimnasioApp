package com.gimnasio.controlador;

import com.gimnasio.modelo.Fechas;
import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.Pago;
import com.gimnasio.modelo.Plan;
import com.gimnasio.servicio.SocioServicio;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Registro de pagos de un cliente ya existente, con su historial y la
 * posibilidad de corregir un pago cargado por error. No toca los datos
 * personales del cliente: para eso está la pantalla de "Actualizar datos"
 * aparte (ActualizarClienteController).
 */
public class RegistrarPagoController {

    @FXML private Label lblCliente;
    @FXML private ComboBox<Plan> cbPlan;
    @FXML private TextField txtMontoPago;
    @FXML private Spinner<Integer> spMeses;
    @FXML private ComboBox<String> cbMetodoPago;
    @FXML private Button btnRegistrarPago;

    @FXML private TableView<Pago> tablaPagos;
    @FXML private TableColumn<Pago, String> colFechaPago;
    @FXML private TableColumn<Pago, String> colPlan;
    @FXML private TableColumn<Pago, String> colMonto;
    @FXML private TableColumn<Pago, String> colVencimiento;
    @FXML private TableColumn<Pago, String> colMetodo;

    private final SocioServicio socioServicio = new SocioServicio();
    private int socioId;
    // 07/09/2026: ya no es la fuente principal del nombre de plan en el
    // historial (cada pago guarda el suyo en pago.getPlanNombre(), fijo
    // desde el momento del cobro) — queda solo como respaldo para pagos
    // viejos, de antes de que existiera esa columna (ver colPlan abajo).
    private java.util.Map<Integer, String> nombresDePlanes = java.util.Map.of();

    @FXML
    public void initialize() {
        cbMetodoPago.setItems(FXCollections.observableArrayList("Efectivo", "Transferencia", "Tarjeta"));
        cbMetodoPago.setValue("Efectivo");

        colFechaPago.setCellValueFactory(d -> new SimpleStringProperty(Fechas.formatear(d.getValue().getFechaPago())));
        // 07/09/2026: preferir el nombre guardado en el propio pago (fijo
        // desde el momento en que se cobró) y sólo recurrir al mapa "en
        // vivo" para pagos viejos, de antes de que existiera esa columna
        // (plan_nombre viene NULL/vacío en esos casos).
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

        // Permite corregir un pago ya cargado (ej. el dueño se equivocó al
        // tipear el monto o la fecha), por doble clic o clic derecho.
        tablaPagos.setRowFactory(tv -> {
            TableRow<Pago> fila = new TableRow<>();

            MenuItem itemEditar = new MenuItem("Editar pago");
            itemEditar.setOnAction(e -> editarPago(fila.getItem()));

            ContextMenu menuFila = new ContextMenu(itemEditar);
            fila.contextMenuProperty().bind(
                    Bindings.when(fila.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(menuFila));

            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty()) {
                    editarPago(fila.getItem());
                }
            });
            return fila;
        });

        PagoUtil.aplicarFormatoDeMiles(txtMontoPago);

        spMeses.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 24, 1));
        spMeses.focusedProperty().addListener((obs, teniaFoco, tieneFoco) -> {
            if (!tieneFoco) {
                spMeses.increment(0);
            }
        });

        try {
            // 07/09/2026: nombresDePlanes (fallback para pagos viejos sin
            // plan_nombre) necesita TODOS los planes, activos e inactivos,
            // para no perder el nombre de un plan ya retirado — pero el
            // combo para elegir el plan de un pago NUEVO solo debe ofrecer
            // los activos.
            List<Plan> todosLosPlanes = socioServicio.listarPlanes();
            nombresDePlanes = todosLosPlanes.stream()
                    .collect(java.util.stream.Collectors.toMap(Plan::getId, Plan::getNombre));
            List<Plan> planesActivos = socioServicio.listarPlanesActivos();
            cbPlan.setItems(FXCollections.observableArrayList(planesActivos));
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los planes: " + e.getMessage());
        }
    }

    /** Llamado justo después de cargar el FXML, con el cliente al que se le va a cobrar. */
    public void inicializarCon(int socioId) {
        this.socioId = socioId;
        try {
            socioServicio.obtenerSocio(socioId).ifPresent(socio -> {
                lblCliente.setText("Cliente: " + socio.getNombreCompleto());
                cbPlan.getItems().stream()
                        .filter(p -> p.getId() == socio.getPlanId())
                        .findFirst()
                        .ifPresent(cbPlan::setValue);
            });
            cargarHistorialPagos();
        } catch (SQLException e) {
            mostrarError("No se pudo cargar el cliente: " + e.getMessage());
        }
    }

    private void cargarHistorialPagos() {
        try {
            List<Pago> pagos = socioServicio.historialDePagos(socioId);
            tablaPagos.setItems(FXCollections.observableArrayList(pagos));
        } catch (SQLException e) {
            mostrarError("No se pudo cargar el historial de pagos: " + e.getMessage());
        }
    }

    @FXML
    public void registrarPago() {
        if (cbPlan.getValue() == null) {
            mostrarError("Elegí un plan antes de registrar el pago.");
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

        try {
            socioServicio.registrarPago(socioId, cbPlan.getValue().getId(), monto, cbMetodoPago.getValue(), meses);
            cargarHistorialPagos();
            txtMontoPago.clear();
            spMeses.getValueFactory().setValue(1);
            String detalleMeses = meses == 1 ? "" : " (" + meses + " meses)";
            mostrarInfo("Pago registrado" + detalleMeses + ". Nuevo vencimiento calculado según el plan.");
        } catch (SQLException e) {
            mostrarError("No se pudo registrar el pago: " + e.getMessage());
        }
    }

    /**
     * Abre un diálogo para corregir un pago ya cargado: fecha de pago, monto,
     * vencimiento y método. Se usa cuando el dueño se equivoca al registrar
     * un pago y necesita arreglarlo sin borrar y volver a cargar todo.
     */
    private void editarPago(Pago pago) {
        if (pago == null) {
            return;
        }

        // 07/09/2026: se guardan los valores de ANTES de tocar el objeto
        // pago (los setters de más abajo lo pisan) para poder dejar un
        // registro en correcciones_pago si algo cambia de verdad — ver
        // SocioServicio.corregirPago().
        java.time.LocalDate fechaPagoAnterior = pago.getFechaPago();
        BigDecimal montoAnterior = pago.getMonto();
        java.time.LocalDate fechaVencimientoAnterior = pago.getFechaVencimiento();
        String metodoPagoAnterior = pago.getMetodoPago();

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Editar pago");
        dialogo.setHeaderText("Corregí los datos de este pago");
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Dialogos.aplicarTema(dialogo);

        DatePicker dpFechaPago = new DatePicker(pago.getFechaPago());
        CalendarioRapido.habilitar(dpFechaPago);
        TextField txtMonto = new TextField();
        PagoUtil.aplicarFormatoDeMiles(txtMonto);
        txtMonto.setText(pago.getMonto().toBigInteger().toString());
        DatePicker dpVencimiento = new DatePicker(pago.getFechaVencimiento());
        CalendarioRapido.habilitar(dpVencimiento);
        ComboBox<String> cbMetodo = new ComboBox<>(
                FXCollections.observableArrayList("Efectivo", "Transferencia", "Tarjeta"));
        cbMetodo.setValue(pago.getMetodoPago());

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(18, 22, 6, 22));
        grid.addRow(0, new Label("Fecha de pago"), dpFechaPago);
        grid.addRow(1, new Label("Monto (Gs.)"), txtMonto);
        grid.addRow(2, new Label("Vencimiento"), dpVencimiento);
        grid.addRow(3, new Label("Método"), cbMetodo);
        dialogo.getDialogPane().setContent(grid);

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != ButtonType.OK) {
            return;
        }

        if (dpFechaPago.getValue() == null || dpVencimiento.getValue() == null) {
            mostrarError("Completá las dos fechas.");
            return;
        }
        if (dpVencimiento.getValue().isBefore(dpFechaPago.getValue())) {
            mostrarError("El vencimiento no puede ser anterior a la fecha de pago.");
            return;
        }
        if (cbMetodo.getValue() == null || cbMetodo.getValue().isBlank()) {
            mostrarError("Elegí el método de pago.");
            return;
        }
        BigDecimal monto = PagoUtil.parsear(txtMonto.getText(), this::mostrarError);
        if (monto == null) {
            return;
        }

        boolean cambioAlgo = !fechaPagoAnterior.equals(dpFechaPago.getValue())
                || montoAnterior.compareTo(monto) != 0
                || !fechaVencimientoAnterior.equals(dpVencimiento.getValue())
                || !java.util.Objects.equals(metodoPagoAnterior, cbMetodo.getValue());

        pago.setFechaPago(dpFechaPago.getValue());
        pago.setMonto(monto);
        pago.setFechaVencimiento(dpVencimiento.getValue());
        pago.setMetodoPago(cbMetodo.getValue());

        try {
            if (cambioAlgo) {
                // Deja un registro de qué tenía el pago antes de corregirlo
                // (correcciones_pago), en vez de perder ese dato en silencio.
                socioServicio.corregirPago(pago, fechaPagoAnterior, montoAnterior,
                        fechaVencimientoAnterior, metodoPagoAnterior);
            }
            cargarHistorialPagos();
            mostrarInfo("Pago actualizado correctamente.");
        } catch (SQLException e) {
            mostrarError("No se pudo actualizar el pago: " + e.getMessage());
        }
    }

    @FXML
    public void cerrar() {
        ((Stage) btnRegistrarPago.getScene().getWindow()).close();
    }

    private void mostrarInfo(String mensaje) {
        Dialogos.mostrarInfo(mensaje);
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Revisá el formulario", mensaje);
    }
}
