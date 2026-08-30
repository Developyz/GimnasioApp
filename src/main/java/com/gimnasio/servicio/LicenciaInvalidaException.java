package com.gimnasio.servicio;

/**
 * Se lanza cuando un archivo de licencia (.lic) que se intenta instalar no
 * es válido: no tiene el formato esperado, la firma no corresponde a la
 * clave pública del programa, o fue generado para otra computadora.
 */
public class LicenciaInvalidaException extends Exception {

    public LicenciaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
