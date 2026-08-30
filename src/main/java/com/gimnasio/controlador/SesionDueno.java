package com.gimnasio.controlador;

/**
 * Recuerda, mientras el programa sigue abierto, si ya se validó la
 * contraseña del dueño en esta sesión de uso. Es solo un flag en memoria:
 * no queda guardado en ningún lado y se resetea cada vez que se abre el
 * programa de nuevo, así que Dashboard y Reportes vuelven a pedir la
 * contraseña en cada arranque.
 */
final class SesionDueno {

    private static boolean autenticado = false;

    private SesionDueno() {
    }

    static boolean estaAutenticado() {
        return autenticado;
    }

    static void marcarAutenticado() {
        autenticado = true;
    }
}
