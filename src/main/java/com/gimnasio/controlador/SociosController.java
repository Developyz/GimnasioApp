package com.gimnasio.controlador;

import com.gimnasio.modelo.EstadoCuota;
import com.gimnasio.modelo.Fechas;
import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.Socio;
import com.gimnasio.modelo.SocioConEstado;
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
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class SociosController {

    /** Opción del filtro que no descarta ninguna fila. */
    private static final String FILTRO_TODOS = "Todos";

    @FXML private TextField txtBusqueda;
    @FXML private ComboBox<String> cbFiltroEstado;
    @FXML private TableView<SocioConEstado> tabla;
    @FXML private TableColumn<SocioConEstado, String> colNombre;
    @FXML private TableColumn<SocioConEstado, String> colDni;
    @FXML private TableColumn<SocioConEstado, String> colEstadoCliente;
    @FXML private TableColumn<SocioConEstado, String> colPlan;
    @FXML private TableColumn<SocioConEstado, String> colMonto;
    @FXML private TableColumn<SocioConEstado, String> colVencimiento;
    @FXML private TableColumn<SocioConEstado, EstadoCuota> colEstado;
    @FXML private TableColumn<SocioConEstado, SocioConEstado> colAcciones;

    private final SocioServicio socioServicio = new SocioServicio();

    @FXML
    public void initialize() {
        colNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSocio().getNombreCompleto()));
        colDni.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSocio().getDni()));
        // Estado DEL CLIENTE (activo/inactivo, lo carga el empleado a mano) —
        // a propósito una columna y una pill distintas de "Cuota" (más abajo),
        // que es el estado de cuota calculado. Antes las dos se llamaban
        // "Estado" a secas y se confundían entre sí.
        colEstadoCliente.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSocio().getEstado()));
        colEstadoCliente.setCellFactory(col -> new CeldaEstadoCliente<>());
        colPlan.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getPlan() != null ? d.getValue().getPlan().getNombre() : "—"));
        colMonto.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getUltimoMonto() != null ? Moneda.formatear(d.getValue().getUltimoMonto()) : "—"));
        colVencimiento.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getProximoVencimiento() != null ? Fechas.formatear(d.getValue().getProximoVencimiento()) : "—"));
        colEstado.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getEstado()));
        colEstado.setCellFactory(col -> new CeldaEstado<>());

        // Columna "Acciones" (Propuesta A, 30/08/2026): la celda vale la
        // propia fila (en vez de un campo puntual), así los botones que
        // arma la celda pueden actuar directo sobre ESE cliente sin
        // depender de que la fila esté seleccionada en la tabla.
        colAcciones.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colAcciones.setCellFactory(col -> crearCeldaAcciones());

        // Filtro por estado de cuota: "Todos" más una entrada por cada
        // categoría real (Al día / Por vencer / Vencido / Sin pagos), con
        // el mismo texto que ya se ve en la columna Cuota.
        ObservableList<String> opcionesFiltro = FXCollections.observableArrayList(FILTRO_TODOS);
        for (EstadoCuota estado : EstadoCuota.values()) {
            opcionesFiltro.add(estado.getEtiqueta());
        }
        cbFiltroEstado.setItems(opcionesFiltro);
        cbFiltroEstado.setValue(FILTRO_TODOS);

        // Búsqueda en vivo (30/08/2026): antes solo filtraba al apretar
        // Enter o el botón "Buscar". Ahora, además, cada letra que se
        // escribe o se borra dispara aplicarFiltros() sola — así que si
        // se va borrando el texto hasta dejarlo vacío, el listado completo
        // vuelve a aparecer sin tener que apretar nada. Enter y "Buscar"
        // se dejan tal cual (siguen andando igual, solo que ya no hace
        // falta usarlos) porque quedan bien en la pantalla.
        txtBusqueda.textProperty().addListener((obs, textoAnterior, textoActual) -> aplicarFiltros());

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

    /**
     * Arma la celda de la columna "Acciones": dos botones chicos, "Editar"
     * y "Pago", que actúan sobre el cliente de esa fila puntual. Va acá
     * (y no como clase aparte tipo CeldaEstado) porque, a diferencia de
     * esas celdas que solo pintan un dato, esta necesita llamar de vuelta
     * a abrirActualizarDatos/abrirRegistrarPago de este controlador.
     */
    private TableCell<SocioConEstado, SocioConEstado> crearCeldaAcciones() {
        return new TableCell<>() {
            private final Button btnEditar = new Button("Editar");
            private final Button btnPago = new Button("Pago");
            private final HBox contenedor = new HBox(6, btnPago, btnEditar);

            {
                btnEditar.getStyleClass().add("boton-fila-tabla");
                btnPago.getStyleClass().addAll("boton-primario", "boton-fila-tabla");
            }

            @Override
            protected void updateItem(SocioConEstado socioConEstado, boolean vacia) {
                super.updateItem(socioConEstado, vacia);
                if (vacia || socioConEstado == null) {
                    setGraphic(null);
                    return;
                }
                int socioId = socioConEstado.getSocio().getId();
                btnEditar.setOnAction(e -> abrirActualizarDatos(socioId));
                btnPago.setOnAction(e -> abrirRegistrarPago(socioId));
                setGraphic(contenedor);
            }
        };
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

    private void confirmarEliminar(SocioConEstado seleccionado) {
        Socio socio = seleccionado.getSocio();
        // 07/09/2026: ya no es un DELETE físico (ver SocioDAO.eliminar) — el
        // texto se actualizó para no decir "se borra todo su historial",
        // que ya no es cierto.
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Seguro que querés eliminar a " + socio.getNombreCompleto() + "?\n"
                        + "Deja de aparecer en el listado, pero su historial de pagos queda guardado.",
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

            Stage ventana = crearVentanaModal("Ficha de cliente", vista, 760, 640);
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

            Stage ventana = crearVentanaModal("Registrar pago", vista, 780, 640);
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
        // Declarar la ventana principal como "dueña" (30/08/2026): sin esto
        // Windows la trataba como una ventana suelta, y el saltito que se
        // veía en la ventana principal al abrir esta (ver VentanaPrincipal)
        // era más notorio.
        if (VentanaPrincipal.obtener() != null) {
            ventana.initOwner(VentanaPrincipal.obtener());
        }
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
