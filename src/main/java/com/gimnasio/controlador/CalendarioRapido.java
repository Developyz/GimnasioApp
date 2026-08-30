package com.gimnasio.controlador;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.skin.DatePickerSkin;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Le agrega al calendario desplegable de un DatePicker la posibilidad de
 * hacer clic sobre el texto del mes/año para elegirlo directamente de una
 * lista, en vez de tener que ir de a un mes por vez con las flechitas.
 *
 * JavaFX no trae esto de fábrica (esa parte del calendario no reacciona a
 * clics): hay que engancharse al contenido del popup que arma el propio
 * DatePicker a través de DatePickerSkin (que sí es API pública) y agregarle
 * el clic al texto del mes/año a mano.
 */
final class CalendarioRapido {

    private static final String[] MESES = {
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private CalendarioRapido() {
    }

    /** Activa el selector rápido de mes/año para un DatePicker. */
    static void habilitar(DatePicker datePicker) {
        datePicker.showingProperty().addListener((obs, estabaAbierto, abierto) -> {
            if (abierto) {
                // El contenido del popup recién queda armado apenas se
                // termina de mostrar, por eso se busca en el siguiente pulso.
                Platform.runLater(() -> engancharClics(datePicker));
            }
        });
    }

    private static void engancharClics(DatePicker datePicker) {
        try {
            if (!(datePicker.getSkin() instanceof DatePickerSkin)) {
                return;
            }
            DatePickerSkin skin = (DatePickerSkin) datePicker.getSkin();
            Node contenido = skin.getPopupContent();
            if (contenido == null) {
                return;
            }
            List<Label> etiquetas = new ArrayList<>();
            recolectarEtiquetas(contenido, etiquetas);
            for (Label etiqueta : etiquetas) {
                etiqueta.setOnMouseClicked(evento -> mostrarSelector(datePicker, etiqueta));
            }
        } catch (Exception ignorado) {
            // Si la estructura interna del popup no es la esperada, que el
            // calendario siga funcionando como siempre (flecha por flecha)
            // en vez de romper la pantalla.
        }
    }

    private static void recolectarEtiquetas(Node nodo, List<Label> destino) {
        if (nodo instanceof Label) {
            destino.add((Label) nodo);
        }
        if (nodo instanceof Parent) {
            for (Node hijo : ((Parent) nodo).getChildrenUnmodifiable()) {
                recolectarEtiquetas(hijo, destino);
            }
        }
    }

    private static void mostrarSelector(DatePicker datePicker, Label origen) {
        LocalDate base = datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now();

        Popup popup = new Popup();
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);

        int[] anioSeleccionado = {base.getYear()};

        Label lblAnio = new Label(String.valueOf(anioSeleccionado[0]));
        lblAnio.getStyleClass().add("selector-rapido-anio");

        Button btnAnioAtras = new Button("◀");
        Button btnAnioAdelante = new Button("▶");
        btnAnioAtras.getStyleClass().add("selector-rapido-flecha");
        btnAnioAdelante.getStyleClass().add("selector-rapido-flecha");

        HBox filaAnio = new HBox(10, btnAnioAtras, lblAnio, btnAnioAdelante);
        filaAnio.setAlignment(Pos.CENTER);

        GridPane grillaMeses = new GridPane();
        grillaMeses.setHgap(6);
        grillaMeses.setVgap(6);
        for (int col = 0; col < 3; col++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3);
            grillaMeses.getColumnConstraints().add(cc);
        }
        for (int i = 0; i < MESES.length; i++) {
            int mes = i + 1;
            Button btnMes = new Button(MESES[i].substring(0, 3));
            btnMes.getStyleClass().add("selector-rapido-mes");
            btnMes.setMaxWidth(Double.MAX_VALUE);
            btnMes.setOnAction(e -> {
                int anio = anioSeleccionado[0];
                int dia = Math.min(base.getDayOfMonth(), YearMonth.of(anio, mes).lengthOfMonth());
                datePicker.setValue(LocalDate.of(anio, mes, dia));
                popup.hide();
                if (!datePicker.isShowing()) {
                    datePicker.show();
                }
            });
            grillaMeses.add(btnMes, i % 3, i / 3);
        }

        btnAnioAtras.setOnAction(e -> {
            anioSeleccionado[0]--;
            lblAnio.setText(String.valueOf(anioSeleccionado[0]));
        });
        btnAnioAdelante.setOnAction(e -> {
            anioSeleccionado[0]++;
            lblAnio.setText(String.valueOf(anioSeleccionado[0]));
        });

        VBox contenido = new VBox(10, filaAnio, grillaMeses);
        contenido.setPadding(new Insets(12));
        contenido.getStyleClass().add("selector-rapido-fecha");
        contenido.getStylesheets().add(CalendarioRapido.class.getResource("/styles/app.css").toExternalForm());

        popup.getContent().add(contenido);

        Point2D punto = origen.localToScreen(0, origen.getHeight());
        if (punto == null) {
            return;
        }
        popup.show(origen, punto.getX(), punto.getY() + 4);
    }
}
