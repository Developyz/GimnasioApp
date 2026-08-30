package com.gimnasio.controlador;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

/**
 * Celda de tabla que muestra el estado del cliente (activo/inactivo) como
 * una "pill" de color, con el mismo lenguaje visual que CeldaEstado usa
 * para el estado de cuota — pero son dos cosas distintas a propósito:
 * esta es si el socio sigue siendo cliente del gimnasio (lo carga el
 * empleado a mano, ver Socio.estado), no si está al día con el pago (eso
 * lo calcula solo EstadoCuota a partir de la fecha de vencimiento). Antes
 * las dos se llamaban "Estado" a secas en distintas pantallas, lo que
 * confundía; separarlas en columnas y pills distintas evita esa mezcla.
 */
public class CeldaEstadoCliente<T> extends TableCell<T, String> {

    @Override
    protected void updateItem(String estado, boolean vacia) {
        super.updateItem(estado, vacia);

        if (vacia || estado == null) {
            setGraphic(null);
            setText(null);
            return;
        }

        boolean activo = "activo".equalsIgnoreCase(estado);
        Label etiqueta = new Label(activo ? "Activo" : "Inactivo");
        etiqueta.getStyleClass().addAll("pill-estado", activo ? "pill-cliente-activo" : "pill-cliente-inactivo");

        setGraphic(etiqueta);
        setText(null);
        setAlignment(Pos.CENTER_LEFT);
    }
}
