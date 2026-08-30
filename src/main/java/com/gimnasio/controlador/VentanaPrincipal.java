package com.gimnasio.controlador;

import javafx.stage.Stage;

/**
 * Guarda una referencia a la ventana principal del programa, para que los
 * diálogos y ventanas secundarias (Alert/Dialog, y los Stage de "Nuevo
 * cliente" / "Actualizar datos" / "Registrar pago" / "Ficha de cliente")
 * puedan declararla como su "dueña" con initOwner().
 *
 * Bug encontrado el 30/08/2026: como la ventana principal arranca
 * maximizada (ver MainApp), en Windows cada vez que una ventana nueva le
 * sacaba el foco (por ejemplo al abrir "Nuevo cliente"), a veces Windows
 * recalculaba el tamaño "maximizado" de la principal y se notaba un
 * saltito de un par de píxeles en lo que estuviera mostrando en ese
 * momento (ej. la tabla de Clientes). Las ventanas se creaban sin owner,
 * así que Windows las trataba como ventanas sueltas en vez de hijas de la
 * principal. MainApp llama a establecer() apenas arranca, antes de
 * mostrar nada, así que ya está disponible para cualquier diálogo o
 * ventana que se abra después (incluida la de licencia).
 */
public final class VentanaPrincipal {

    private static Stage stage;

    private VentanaPrincipal() {
    }

    public static void establecer(Stage ventana) {
        stage = ventana;
    }

    public static Stage obtener() {
        return stage;
    }
}
