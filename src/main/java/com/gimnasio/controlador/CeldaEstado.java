package com.gimnasio.controlador;

import com.gimnasio.modelo.EstadoCuota;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

/**
 * Celda de tabla reutilizable que muestra el estado de una cuota como una
 * "pill" de color (verde/amarillo/rojo/gris) en vez de texto plano, para
 * que se pueda distinguir de un vistazo sin tener que leer cada fila.
 */
public class CeldaEstado<T> extends TableCell<T, EstadoCuota> {

    @Override
    protected void updateItem(EstadoCuota estado, boolean vacia) {
        super.updateItem(estado, vacia);

        if (vacia || estado == null) {
            setGraphic(null);
            setText(null);
            return;
        }

        Label etiqueta = new Label(estado.getEtiqueta());
        etiqueta.getStyleClass().addAll("pill-estado", estado.getClaseCssPill());

        setGraphic(etiqueta);
        setText(null);
        setAlignment(Pos.CENTER_LEFT);
    }
}
