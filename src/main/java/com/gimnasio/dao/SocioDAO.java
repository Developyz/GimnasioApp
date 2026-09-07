package com.gimnasio.dao;

import com.gimnasio.modelo.Socio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SocioDAO {

    public List<Socio> listarTodos() throws SQLException {
        String sql = "SELECT id, nombre, apellido, dni, telefono, email, fecha_alta, plan_id, estado "
                + "FROM socios WHERE eliminado = 0 ORDER BY apellido, nombre";
        List<Socio> socios = new ArrayList<>();
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                socios.add(mapear(rs));
            }
        }
        return socios;
    }

    public List<Socio> buscar(String textoBusqueda) throws SQLException {
        String sql = "SELECT id, nombre, apellido, dni, telefono, email, fecha_alta, plan_id, estado "
                + "FROM socios "
                + "WHERE eliminado = 0 AND (LOWER(nombre) LIKE ? OR LOWER(apellido) LIKE ? OR dni LIKE ?) "
                + "ORDER BY apellido, nombre";
        String comodin = "%" + textoBusqueda.toLowerCase() + "%";
        List<Socio> socios = new ArrayList<>();
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, comodin);
            ps.setString(2, comodin);
            ps.setString(3, comodin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    socios.add(mapear(rs));
                }
            }
        }
        return socios;
    }

    public Optional<Socio> obtenerPorId(int id) throws SQLException {
        String sql = "SELECT id, nombre, apellido, dni, telefono, email, fecha_alta, plan_id, estado "
                + "FROM socios WHERE id = ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
            }
        }
        return Optional.empty();
    }

    /** Inserta el socio y le completa el id generado por la base. */
    public Socio crear(Socio socio) throws SQLException {
        String sql = "INSERT INTO socios (nombre, apellido, dni, telefono, email, fecha_alta, plan_id, estado) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            completarParametros(ps, socio);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    socio.setId(keys.getInt(1));
                }
            }
        }
        return socio;
    }

    public void actualizar(Socio socio) throws SQLException {
        String sql = "UPDATE socios SET nombre = ?, apellido = ?, dni = ?, telefono = ?, email = ?, "
                + "fecha_alta = ?, plan_id = ?, estado = ? WHERE id = ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            completarParametros(ps, socio);
            ps.setInt(9, socio.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Actualiza solo el plan del socio (sin tocar el resto de sus datos) —
     * la usa SocioServicio.registrarPago() para que el plan elegido al
     * cobrar una cuota quede como el plan "actual" del socio, aunque sea
     * distinto al que tenía antes (ver también pagos.plan_id, que guarda el
     * plan de cada pago puntual, no el actual).
     */
    public void actualizarPlan(int socioId, int planId) throws SQLException {
        String sql = "UPDATE socios SET plan_id = ? WHERE id = ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, planId);
            ps.setInt(2, socioId);
            ps.executeUpdate();
        }
    }

    /**
     * 07/09/2026: baja lógica, no DELETE físico — antes esto era un
     * `DELETE FROM socios` que arrastraba (ON DELETE CASCADE) todo el
     * historial de pagos del socio, sin posibilidad de deshacer. Ahora
     * solo se marca `eliminado = 1`: el socio desaparece de listarTodos()
     * y buscar() (deja de aparecer en toda la app), pero sus pagos y sus
     * datos siguen en la base por si hace falta consultarlos después.
     */
    public void eliminar(int id) throws SQLException {
        String sql = "UPDATE socios SET eliminado = 1 WHERE id = ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void completarParametros(PreparedStatement ps, Socio socio) throws SQLException {
        ps.setString(1, socio.getNombre());
        ps.setString(2, socio.getApellido());
        ps.setString(3, socio.getDni());
        ps.setString(4, socio.getTelefono());
        ps.setString(5, socio.getEmail());
        ps.setString(6, socio.getFechaAlta().toString());
        ps.setInt(7, socio.getPlanId());
        ps.setString(8, socio.getEstado());
    }

    private Socio mapear(ResultSet rs) throws SQLException {
        Socio socio = new Socio();
        socio.setId(rs.getInt("id"));
        socio.setNombre(rs.getString("nombre"));
        socio.setApellido(rs.getString("apellido"));
        socio.setDni(rs.getString("dni"));
        socio.setTelefono(rs.getString("telefono"));
        socio.setEmail(rs.getString("email"));
        socio.setFechaAlta(java.time.LocalDate.parse(rs.getString("fecha_alta")));
        socio.setPlanId(rs.getInt("plan_id"));
        socio.setEstado(rs.getString("estado"));
        return socio;
    }
}
