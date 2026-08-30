package com.gimnasio.modelo;

/**
 * La contraseña del dueño, guardada como un hash SHA-256 más la sal
 * aleatoria con la que se calculó (nunca se guarda la contraseña en
 * texto plano). Ver AutenticacionServicio para cómo se genera y valida.
 */
public class CredencialDueno {

    private final String hash;
    private final String sal;

    public CredencialDueno(String hash, String sal) {
        this.hash = hash;
        this.sal = sal;
    }

    public String getHash() {
        return hash;
    }

    public String getSal() {
        return sal;
    }
}
