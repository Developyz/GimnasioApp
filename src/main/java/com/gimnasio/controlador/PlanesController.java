package com.gimnasio.controlador;

import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.Plan;
import com.gimnasio.servicio.PlanServicio;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 07/09/2026: pantalla de "Planes y precios" (Configuración → Administrar) —
 * el ítem más grande de la auditoría de integridad y reglas de negocio.
 * Antes el dueño solo podía crear o cambiar un plan entrando a mano a la
 * base de datos con una herramienta externa; ahora tiene su propia
 * pantalla, con el mismo patrón visual que el resto de la app (tabla estilo
 * Clientes, diálogo estilo "Editar pago"). Ver planes-boceto.html.
 *
 * "Inactivar" en vez de borrar: ver PlanServicio para el porqué.
 */
public class PlanesController {

    @FXML private TableView<Plan> tabla;
    @FXML private TableColumn<Plan, String> colNombre;
    @FXML private TableColumn<Plan, String> colPrecio;
    @FXML private TableColumn<Plan, String> colDuracion;
    @FXML private TableColumn<Plan, String> colEstado;
    @FXML private TableColumn<Plan, Plan> colAcciones;

    private final PlanServicio planServicio = new PlanServicio();

    @FXML
    public void initialize() {
        colNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombre()));
        colPrecio.setCellValueFactory(d -> new SimpleStringProperty(Moneda.formatear(d.getValue().getPrecio())));
        colDuracion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDuracionDias() + " días"));
        // Reutiliza la misma pill que ya usa la columna "Estado del
        // cliente" de Clientes (CeldaEstadoCliente) — activo/inactivo es
        // el mismo lenguaje visual en los dos lados.
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActivo() ? "activo" : "inactivo"));
        colEstado.setCellFactory(col -> new CeldaEstadoCliente<>());
        colAcciones.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colAcciones.setCellFactory(col -> crearCeldaAcciones());

        cargarTabla();
    }

    @FXML
    public void nuevoPlan() {
        abrirDialogoPlan(null);
    }

    /**
     * Arma la celda de "Acciones": "Editar" siempre, y "Inactivar" o
     * "Reactivar" según el estado actual del plan de esa fila — mismo
     * patrón que crearCeldaAcciones() en SociosController.
     */
    private TableCell<Plan, Plan> crearCeldaAcciones() {
        return new TableCell<>() {
            private final Button btnEditar = new Button("Editar");
            private final Button btnActivar = new Button();
            private final HBox contenedor = new HBox(6, btnEditar, btnActivar);

            {
                btnEditar.getStyleClass().add("boton-fila-tabla");
                btnActivar.getStyleClass().add("boton-fila-tabla");
            }

            @Override
            protected void updateItem(Plan plan, boolean vacia) {
                super.updateItem(plan, vacia);
                if (vacia || plan == null) {
                    setGraphic(null);
                    return;
                }
                btnEditar.setOnAction(e -> abrirDialogoPlan(plan));
                if (plan.isActivo()) {
                    btnActivar.setText("Inactivar");
                    btnActivar.setOnAction(e -> confirmarInactivar(plan));
                } else {
                    btnActivar.setText("Reactivar");
                    btnActivar.setOnAction(e -> reactivarPlan(plan));
                }
                setGraphic(contenedor);
            }
        };
    }

    /**
     * Diálogo de alta/edición (mismo patrón que
     * RegistrarPagoController.editarPago: un Dialog simple con un
     * GridPane, sin FXML aparte). planExistente null = "Nuevo plan".
     */
    private void abrirDialogoPlan(Plan planExistente) {
        boolean esNuevo = planExistente == null;

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle(esNuevo ? "Nuevo plan" : "Editar plan");
        dialogo.setHeaderText("Cargá los datos del plan que vende el gimnasio");
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Dialogos.aplicarTema(dialogo);

        TextField txtNombre = new TextField(esNuevo ? "" : planExistente.getNombre());
        TextField txtPrecio = new TextField();
        PagoUtil.aplicarFormatoDeMiles(txtPrecio);
        if (!esNuevo && planExistente.getPrecio() != null) {
            txtPrecio.setText(planExistente.getPrecio().toBigInteger().toString());
        }
        TextField txtDuracion = new TextField(esNuevo ? "" : String.valueOf(planExistente.getDuracionDias()));
        txtDuracion.setTextFormatter(new TextFormatter<String>(cambio ->
                cambio.getControlNewText().matches("[0-9]{0,4}") ? cambio : null));

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(18, 22, 6, 22));
        grid.addRow(0, new Label("Nombre"), txtNombre);
        grid.addRow(1, new Label("Precio (Gs.)"), txtPrecio);
        grid.addRow(2, new Label("Duración (días)"), txtDuracion);
        dialogo.getDialogPane().setContent(grid);

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != ButtonType.OK) {
            return;
        }

        if (txtNombre.getText() == null || txtNombre.getText().isBlank()) {
            mostrarError("Ingresá el nombre del plan.");
            return;
        }
        BigDecimal precio = parsearPrecio(txtPrecio.getText());
        if (precio == null) {
            mostrarError("Ingresá el precio del plan.");
            return;
        }
        Integer duracion = parsearEntero(txtDuracion.getText());
        if (duracion == null || duracion <= 0) {
            mostrarError("Ingresá la duración en días (mayor a cero).");
            return;
        }

        try {
            if (esNuevo) {
                planServicio.crearPlan(txtNombre.getText(), precio, duracion);
                mostrarInfo("Plan creado correctamente.");
            } else {
                planServicio.actualizarPlan(planExistente.getId(), txtNombre.getText(), precio, duracion);
                mostrarInfo("Plan actualizado correctamente.");
            }
            cargarTabla();
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
        } catch (SQLException e) {
            mostrarError("No se pudo guardar el plan: " + e.getMessage());
        }
    }

    private void confirmarInactivar(Plan plan) {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Inactivar el plan \"" + plan.getNombre() + "\"?\n"
                        + "Deja de aparecer para elegir en clientes o pagos nuevos, pero los que ya lo "
                        + "tienen asignado no se tocan.",
                ButtonType.CANCEL, ButtonType.OK);
        confirmacion.setHeaderText("Inactivar plan");
        Dialogos.aplicarTema(confirmacion);

        confirmacion.showAndWait().ifPresent(boton -> {
            if (boton == ButtonType.OK) {
                try {
                    planServicio.inactivarPlan(plan.getId());
                    cargarTabla();
                } catch (SQLException e) {
                    mostrarError("No se pudo inactivar el plan: " + e.getMessage());
                }
            }
        });
    }

    private void reactivarPlan(Plan plan) {
        try {
            planServicio.reactivarPlan(plan.getId());
            cargarTabla();
        } catch (SQLException e) {
            mostrarError("No se pudo reactivar el plan: " + e.getMessage());
        }
    }

    private void cargarTabla() {
        try {
            tabla.setItems(FXCollections.observableArrayList(planServicio.listarTodos()));
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los planes: " + e.getMessage());
        }
    }

    /** A propósito sin el mínimo de PagoUtil.parsear (ese es un mínimo de cuota, no de precio de plan). */
    private BigDecimal parsearPrecio(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String soloDigitos = texto.trim().replaceAll("[^0-9]", "");
        if (soloDigitos.isEmpty()) {
            return null;
        }
        return new BigDecimal(soloDigitos);
    }

    private Integer parsearEntero(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void mostrarInfo(String mensaje) {
        Dialogos.mostrarInfo(mensaje);
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Revisá el formulario", mensaje);
    }
}
