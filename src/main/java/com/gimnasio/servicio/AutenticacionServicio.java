package com.gimnasio.servicio;

import com.gimnasio.dao.CredencialDAO;
import com.gimnasio.modelo.CredencialDueno;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Controla el acceso a las secciones reservadas al dueño (Dashboard y
 * Reportes). La contraseña nunca se guarda en texto plano: se guarda un
 * hash SHA-256 junto con una sal aleatoria propia de esa contraseña, y
 * para validar un intento se vuelve a calcular el hash con la misma sal
 * y se compara contra el guardado.
 */
public class AutenticacionServicio {

    private static final int LARGO_SAL_BYTES = 16;

    private final CredencialDAO credencialDAO = new CredencialDAO();

    /** false la primera vez que se abre una sección reservada: todavía no se eligió contraseña. */
    public boolean tieneCredencialConfigurada() throws SQLException {
        return credencialDAO.obtener().isPresent();
    }

    public void configurarPassword(String passwordNueva) throws SQLException {
        byte[] sal = generarSal();
        String hash = calcularHash(passwordNueva, sal);
        credencialDAO.guardar(hash, aHex(sal));
    }

    public boolean validarPassword(String passwordIngresada) throws SQLException {
        Optional<CredencialDueno> credencial = credencialDAO.obtener();
        if (credencial.isEmpty()) {
            return false;
        }
        byte[] sal = desdeHex(credencial.get().getSal());
        String hashIngresado = calcularHash(passwordIngresada, sal);
        return hashIngresado.equals(credencial.get().getHash());
    }

    private static byte[] generarSal() {
        byte[] sal = new byte[LARGO_SAL_BYTES];
        new SecureRandom().nextBytes(sal);
        return sal;
    }

    private static String calcularHash(String password, byte[] sal) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(sal);
            byte[] hash = digest.digest((password == null ? "" : password).getBytes(StandardCharsets.UTF_8));
            return aHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 es parte estándar de toda JVM; esto no debería pasar nunca.
            throw new IllegalStateException("SHA-256 no está disponible en esta instalación de Java", e);
        }
    }

    private static String aHex(byte[] datos) {
        StringBuilder resultado = new StringBuilder(datos.length * 2);
        for (byte b : datos) {
            // b es un byte con signo: enmascarar con 0xFF antes de formatear,
            // si no un byte negativo (>= 0x80) sale mal representado.
            resultado.append(String.format("%02x", b & 0xFF));
        }
        return resultado.toString();
    }

    private static byte[] desdeHex(String hex) {
        int largo = hex.length();
        byte[] datos = new byte[largo / 2];
        for (int i = 0; i < largo; i += 2) {
            datos[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4) + Character.digit(hex.charAt(i + 1), 16));
        }
        return datos;
    }
}
