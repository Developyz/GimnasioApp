package com.gimnasio.controlador;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Pantalla de Configuración (07/09/2026): agrupa los ajustes generales del
 * sistema bajo un ícono propio en el menú lateral, en vez de dejarlos
 * sueltos por otras pantallas. "Cambiar contraseña del dueño" antes vivía
 * como un link en Reportes; "Planes y precios" (07/09/2026) abre la nueva
 * pantalla de administración de planes como ventana modal, mismo patrón
 * que "Nuevo cliente" en SociosController. "Días para avisar vencimiento"
 * sigue deshabilitada en el FXML — mejora pendiente de la auditoría de
 * integridad y reglas de negocio, todavía no implementada.
 */
public class ConfiguracionController {

    /**
     * El caso "el dueño sabe la contraseña actual y quiere cambiarla" — el
     * caso contrario, "se la olvidó", no vive acá: pasa por DialogoAcceso
     * ("¿Olvidaste tu contraseña?") en el momento de pedir acceso, con un
     * código que genera Dan para ese equipo puntual (ver
     * RestablecimientoAccesoServicio y herramientas-dueno/
     * RestablecerAcceso.java).
     */
    @FXML
    public void cambiarPassword() {
        DialogoAcceso.pedirCambiarPassword();
    }

    /**
     * 07/09/2026: abre "Planes y precios" como ventana modal — el ítem más
     * grande de la auditoría de integridad y reglas de negocio. No hay
     * nada que refrescar acá al volver (a diferencia de SociosController
     * con cargarTodos()) porque Configuración no muestra datos de planes.
     */
    @FXML
    public void abrirPlanes() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/planes.fxml"));
            Parent vista = loader.load();

            Stage ventana = crearVentanaModal("Planes y precios", vista, 700, 560);
            ventana.showAndWait();
        } catch (Exception e) {
            Dialogos.mostrarError("Ocurrió un error", "No se pudo abrir Planes y precios: " + e.getMessage());
        }
    }

    /** Mismo patrón que crearVentanaModal en SociosController. */
    private Stage crearVentanaModal(String titulo, Parent vista, int ancho, int alto) {
        Stage ventana = new Stage();
        ventana.getIcons().add(new Image(getClass().getResourceAsStream("/img/icono.png")));

        Scene escena = new Scene(vista, ancho, alto);
        escena.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());

        ventana.setTitle(titulo);
        ventana.initModality(Modality.APPLICATION_MODAL);
        if (VentanaPrincipal.obtener() != null) {
            ventana.initOwner(VentanaPrincipal.obtener());
        }
        ventana.setScene(escena);
        return ventana;
    }
}
