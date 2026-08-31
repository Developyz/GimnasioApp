package com.gimnasio.dao;

import com.gimnasio.modelo.CredencialDueno;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Acceso a la única fila (id = 1) que guarda la contraseña del dueño, como
 * hash + sal. Si no hay ninguna fila todavía, es que nunca se configuró
 * una contraseña (primera vez que se abre una sección reservada).
 */
public class CredencialDAO {

    public Optional<CredencialDueno> obtener() throws SQLException {
        String sql = "SELECT hash, sal FROM credencial_dueno WHERE id = 1";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return Optional.of(new CredencialDueno(rs.getString("hash"), rs.getString("sal")));
            }
            return Optional.empty();
        }
    }

    /** Crea la credencial si no existe, o la reemplaza si el dueño cambia la contraseña. */
    public void guardar(String hash, String sal) throws SQLException {
        String sql = "INSERT INTO credencial_dueno (id, hash, sal) VALUES (1, ?, ?) "
                + "ON CONFLICT(id) DO UPDATE SET hash = excluded.hash, sal = excluded.sal";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setString(2, sal);
            ps.executeUpdate();
        }
    }

    /**
     * Borra la credencial guardada (31/08/2026: restablecimiento de
     * contraseña por código firmado — ver RestablecimientoAccesoServicio).
     * Después de esto, tieneCredencialConfigurada() vuelve a dar false,
     * así que la próxima vez que se pida acceso el programa hace crear
     * una contraseña nueva en vez de pedir la vieja.
     */
    public void borrar() throws SQLException {
        String sql = "DELETE FROM credencial_dueno WHERE id = 1";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }
}
