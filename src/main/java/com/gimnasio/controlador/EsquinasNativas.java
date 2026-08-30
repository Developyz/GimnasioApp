package com.gimnasio.controlador;

import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import javafx.scene.control.Dialog;

/**
 * Windows 11 redondea automáticamente las esquinas de cualquier ventana
 * nativa, incluida la de estos diálogos —que usan la decoración default de
 * JavaFX a propósito, ver DialogoAcceso—. JavaFX no tiene forma de pedir
 * esquinas rectas por su cuenta, así que hay que llamar directamente a la
 * API de Windows (DwmSetWindowAttribute) para el "molde" del diálogo salga
 * rectangular en vez de con las puntas redondeadas.
 *
 * En cualquier sistema que no sea Windows 11 esto no hace nada (falla en
 * silencio y el diálogo queda con lo que le ponga el sistema operativo por
 * defecto), así que es seguro dejarla puesta sin condicionar por SO.
 */
final class EsquinasNativas {

    /** Códigos de la API de Windows (dwmapi.h): "no redondees esta ventana". */
    private static final int DWMWA_WINDOW_CORNER_PREFERENCE = 33;
    private static final int DWMWCP_DONOTROUND = 1;

    private interface Dwmapi extends Library {
        Dwmapi INSTANCE = Native.load("dwmapi", Dwmapi.class);

        int DwmSetWindowAttribute(Pointer hwnd, int dwAttribute, Pointer pvAttribute, int cbAttribute);
    }

    private interface User32 extends Library {
        User32 INSTANCE = Native.load("user32", User32.class);

        Pointer FindWindowW(String lpClassName, String lpWindowTitle);
    }

    private EsquinasNativas() {
    }

    /**
     * Le saca el redondeo de esquinas a la ventana nativa de este diálogo.
     * Hay que llamarla recién cuando el diálogo ya se mostró (ej. en
     * setOnShown) porque busca la ventana de Windows por su título, y hasta
     * ese momento la ventana nativa todavía no existe.
     */
    static void sacarEsquinasRedondeadas(Dialog<?> dialogo) {
        try {
            Pointer hwnd = User32.INSTANCE.FindWindowW(null, dialogo.getTitle());
            if (hwnd == null) {
                return;
            }
            Memory valor = new Memory(4);
            valor.setInt(0, DWMWCP_DONOTROUND);
            Dwmapi.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, valor, 4);
        } catch (Throwable ignorado) {
            // No es Windows 11, no está la librería, o cualquier otra cosa
            // rara: el diálogo sigue funcionando igual, solo que con las
            // esquinas que le ponga el sistema operativo por defecto.
        }
    }
}
