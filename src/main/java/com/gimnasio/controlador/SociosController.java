package com.gimnasio.controlador;

import com.gimnasio.modelo.EstadoCuota;
import com.gimnasio.modelo.Fechas;
import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.Socio;
import com.gimnasio.modelo.SocioConEstado;
import com.gimnasio.servicio.ExportacionServicio;
import com.gimnasio.servicio.SocioServicio;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class SociosController {

    /** Opción del filtro que no descarta ninguna fila. */
    private static final String FILTRO_TODOS = "Todos";

    @FXML private TextField txtBusqueda;
    @FXML private ComboBox<String> cbFiltroEstado;
    @FXML private Button btnActualizarDatos;
    @FXML private Button btnRegistrarPago;
    @FXML private TableView<SocioConEstado> tabla;
    @FXML private TableColumn<SocioConEstado, String> colNombre;
    @FXML private TableColumn<SocioConEstado, String> colDni;
    @FXML private TableColumn<SocioConEstado, String> colPlan;
    @FXML private TableColumn<SocioConEstado, String> colMonto;
    @FXML private TableColumn<SocioConEstado, String> colVencimiento;
    @FXML private TableColumn<SocioConEstado, EstadoCuota> colEstado;

    private final SocioServicio socioServicio = new SocioServicio();
    private final ExportacionServicio exportacionServicio = new ExportacionServicio();

    @FXML
    public void initialize() {
        colNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSocio().getNombreCompleto()));
        colDni.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSocio().getDni()));
        colPlan.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getPlan() != null ? d.getValue().getPlan().getNombre() : "—"));
        colMonto.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getUltimoMonto() != null ? Moneda.formatear(d.getValue().getUltimoMonto()) : "—"));
        colVencimiento.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getProximoVencimiento() != null ? Fechas.formatear(d.getValue().getProximoVencimiento()) : "—"));
        colEstado.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getEstado()));
        colEstado.setCellFactory(col -> new CeldaEstado<>());

        // Filtro por estado de cuota: "Todos" más una entrada por cada
        // categoría real (Al día / Por vencer / Vencido / Sin pagos), con
        // el mismo texto que ya se ve en la columna Estado.
        ObservableList<String> opcionesFiltro = FXCollections.observableArrayList(FILTRO_TODOS);
        for (EstadoCuota estado : EstadoCuota.values()) {
            opcionesFiltro.add(estado.getEtiqueta());
        }
        cbFiltroEstado.setItems(opcionesFiltro);
        cbFiltroEstado.setValue(FILTRO_TODOS);

        // "Actualizar datos" y "Registrar pago" actúan sobre la fila
        // seleccionada, así que no tienen sentido sin una selección.
        btnActualizarDatos.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());
        btnRegistrarPago.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());

        tabla.setRowFactory(tv -> {
            TableRow<SocioConEstado> fila = new TableRow<>();

            MenuItem itemVer = new MenuItem("Ver ficha");
            itemVer.setOnAction(e -> abrirVista(fila.getItem().getSocio().getId()));

            MenuItem itemActualizar = new MenuItem("Actualizar datos");
            itemActualizar.setOnAction(e -> abrirActualizarDatos(fila.getItem().getSocio().getId()));

            MenuItem itemPago = new MenuItem("Registrar pago");
            itemPago.setOnAction(e -> abrirRegistrarPago(fila.getItem().getSocio().getId()));

            MenuItem itemEliminar = new MenuItem("Eliminar cliente");
            itemEliminar.setOnAction(e -> confirmarEliminar(fila.getItem()));

            ContextMenu menuFila = new ContextMenu(itemVer, itemActualizar, itemPago, itemEliminar);
            // Que el menú de clic derecho solo aparezca sobre filas con datos, no en el espacio vacío de abajo.
            fila.contextMenuProperty().bind(
                    Bindings.when(fila.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(menuFila));

            // El doble clic abre la ficha en modo solo lectura: para editar
            // algo hay que usar a propósito uno de los botones de arriba.
            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty()) {
                    abrirVista(fila.getItem().getSocio().getId());
                }
            });
            return fila;
        });

        cargarTodos();
    }

    @FXML
    public void buscar() {
        aplicarFiltros();
    }

    /** Se llama cada vez que cambia el combo de estado (Al día / Por vencer / Vencido / Sin pagos / Todos). */
    @FXML
    public void filtrarPorEstado() {
        aplicarFiltros();
    }

    @FXML
    public void nuevoSocio() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/nuevo_cliente.fxml"));
            Parent vista = loader.load();

            Stage ventana = crearVentanaModal("Nuevo cliente", vista, 640, 600);
            ventana.showAndWait();
            cargarTodos();
        } catch (Exception e) {
            mostrarError("No se pudo abrir el alta de cliente: " + e.getMessage());
        }
    }

    @FXML
    public void actualizarDatos() {
        SocioConEstado seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            abrirActualizarDatos(seleccionado.getSocio().getId());
        }
    }

    @FXML
    public void registrarPago() {
        SocioConEstado seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            abrirRegistrarPago(seleccionado.getSocio().getId());
        }
    }

    @FXML
    public void exportarExcel() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar listado de clientes");
        selector.setInitialFileName("clientes.xlsx");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));

        File destino = selector.showSaveDialog(tabla.getScene().getWindow());
        if (destino == null) {
            return;
        }

        try {
            exportacionServicio.exportarSociosExcel(tabla.getItems(), destino);
            mostrarInfo("Listado exportado a:\n" + destino.getAbsolutePath());
        } catch (IOException e) {
            mostrarError("No se pudo exportar el listado: " + e.getMessage());
        }
    }

    private void confirmarEliminar(SocioConEstado seleccionado) {
        Socio socio = seleccionado.getSocio();
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Seguro que querés eliminar a " + socio.getNombreCompleto() + "?\n"
                        + "También se borra todo su historial de pagos, y no se puede deshacer.",
                ButtonType.CANCEL, ButtonType.OK);
        confirmacion.setHeaderText("Eliminar cliente");
        Dialogos.aplicarTema(confirmacion);

        confirmacion.showAndWait().ifPresent(boton -> {
            if (boton == ButtonType.OK) {
                try {
                    socioServicio.eliminarSocio(socio.getId());
                    cargarTodos();
                } catch (SQLException e) {
                    mostrarError("No se pudo eliminar el cliente: " + e.getMessage());
                }
            }
        });
    }

    /**
     * Vuelve a cargar el listado aplicando a la vez el texto de búsqueda y
     * el filtro de estado, los dos que haya elegidos en ese momento. Se usa
     * tanto al escribir/buscar como después de cualquier alta, edición,
     * pago o baja, así la lista se queda mostrando lo que corresponde en
     * vez de volver siempre a "todos".
     */
    private void aplicarFiltros() {
        String texto = txtBusqueda.getText();
        String filtro = cbFiltroEstado.getValue();
        try {
            List<SocioConEstado> resultado = (texto == null || texto.isBlank())
                    ? socioServicio.listarSociosConEstado()
                    : socioServicio.buscarSociosConEstado(texto.trim());
            if (filtro != null && !filtro.equals(FILTRO_TODOS)) {
                resultado = resultado.stream()
                        .filter(sce -> sce.getEstado() != null && sce.getEstado().getEtiqueta().equals(filtro))
                        .collect(Collectors.toList());
            }
            tabla.setItems(FXCollections.observableArrayList(resultado));
        } catch (SQLException e) {
            mostrarError("No se pudieron cargar los clientes: " + e.getMessage());
        }
    }

    /** Alias de aplicarFiltros(): se llama igual que antes desde el resto del controlador. */
    private void cargarTodos() {
        aplicarFiltros();
    }

    /** Abre la ficha de un cliente en modo solo lectura (doble clic o "Ver ficha"). */
    private void abrirVista(int socioId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ficha_cliente_vista.fxml"));
            Parent vista = loader.load();

            FichaClienteVistaController controlador = loader.getController();
            controlador.inicializarCon(socioId);

            Stage ventana = crearVentanaModal("Ficha de cliente", vista, 620, 640);
            ventana.showAndWait();
        } catch (Exception e) {
            mostrarError("No se pudo abrir la ficha del cliente: " + e.getMessage());
        }
    }

    /** Abre la edición de los datos personales de un cliente ya existente. */
    private void abrirActualizarDatos(int socioId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/actualizar_cliente.fxml"));
            Parent vista = loader.load();

            ActualizarClienteController controlador = loader.getController();
            controlador.inicializarCon(socioId);

            Stage ventana = crearVentanaModal("Actualizar datos", vista, 620, 560);
            ventana.showAndWait();
            cargarTodos();
        } catch (Exception e) {
            mostrarError("No se pudo abrir la edición del cliente: " + e.getMessage());
        }
    }

    /** Abre el registro de pagos y el historial de un cliente ya existente. */
    private void abrirRegistrarPago(int socioId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/registrar_pago.fxml"));
            Parent vista = loader.load();

            RegistrarPagoController controlador = loader.getController();
            controlador.inicializarCon(socioId);

            Stage ventana = crearVentanaModal("Registrar pago", vista, 700, 640);
            ventana.showAndWait();
            cargarTodos();
        } catch (Exception e) {
            mostrarError("No se pudo abrir el registro de pagos: " + e.getMessage());
        }
    }

    private Stage crearVentanaModal(String titulo, Parent vista, int ancho, int alto) {
        Stage ventana = new Stage();
        ventana.getIcons().add(new Image(getClass().getResourceAsStream("/img/icono.png")));

        Scene escena = new Scene(vista, ancho, alto);
        escena.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());

        ventana.setTitle(titulo);
        ventana.initModality(Modality.APPLICATION_MODAL);
        ventana.setScene(escena);
        return ventana;
    }

    private void mostrarInfo(String mensaje) {
        Dialogos.mostrarInfo(mensaje);
    }

    private void mostrarError(String mensaje) {
        Dialogos.mostrarError("Ocurrió un error", mensaje);
    }
}
