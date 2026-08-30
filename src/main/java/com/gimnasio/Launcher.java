package com.gimnasio;

/**
 * Punto de entrada real que arranca la aplicación.
 *
 * Existe como clase separada de MainApp por una particularidad de
 * JavaFX: desde Java 11 el runtime de JavaFX no viene incluido en el
 * JDK, y si la clase que Java ejecuta primero es directamente la que
 * extiende javafx.application.Application (nuestro MainApp), algunas
 * formas de lanzar la app (el botón "Run" de NetBeans, un jar armado
 * a mano, etc.) tiran el error "JavaFX runtime components are
 * missing" aunque las librerías estén perfectamente agregadas como
 * dependencia. Arrancar desde esta clase intermedia evita ese chequeo.
 */
public class Launcher {

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
