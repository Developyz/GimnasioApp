package com.gimnasio.controlador;

import javafx.fxml.FXML;

/**
 * Pantalla de Configuración (07/09/2026): agrupa los ajustes generales del
 * sistema bajo un ícono propio en el menú lateral, en vez de dejarlos
 * sueltos por otras pantallas. Hoy solo tiene "Cambiar contraseña del
 * dueño" (antes vivía como un link en Reportes); las filas de "Planes y
 * precios" y "Días para avisar vencimiento" están en el FXML pero
 * deshabilitadas — son mejoras pendientes documentadas en la auditoría de
 * integridad y reglas de negocio, no implementadas todavía.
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
}
