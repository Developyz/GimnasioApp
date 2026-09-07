package com.gimnasio.dao;

import com.gimnasio.modelo.Plan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlanDAO {

    /** Todos los planes, activos e inactivos — para la pantalla de administración y para no perder el nombre de planes viejos. */
    public List<Plan> listarTodos() throws SQLException {
        String sql = "SELECT id, nombre, precio, duracion_dias, activo FROM planes ORDER BY nombre";
        List<Plan> planes = new ArrayList<>();
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                planes.add(mapear(rs));
            }
        }
        return planes;
    }

    /** Solo los planes activos — para elegir un plan al dar de alta un cliente o cargar un pago nuevo. */
    public List<Plan> listarActivos() throws SQLException {
        String sql = "SELECT id, nombre, precio, duracion_dias, activo FROM planes WHERE activo = 1 ORDER BY nombre";
        List<Plan> planes = new ArrayList<>();
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                planes.add(mapear(rs));
            }
        }
        return planes;
    }

    public Optional<Plan> obtenerPorId(int id) throws SQLException {
        String sql = "SELECT id, nombre, precio, duracion_dias, activo FROM planes WHERE id = ?";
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

    /** Un plan nuevo siempre nace activo; para inactivarlo está cambiarActivo(). */
    public Plan insertar(Plan plan) throws SQLException {
        String sql = "INSERT INTO planes (nombre, precio, duracion_dias, activo) VALUES (?, ?, ?, 1)";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, plan.getNombre());
            ps.setBigDecimal(2, plan.getPrecio());
            ps.setInt(3, plan.getDuracionDias());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    plan.setId(keys.getInt(1));
                }
            }
        }
        plan.setActivo(true);
        return plan;
    }

    /** Actualiza nombre/precio/duración. El estado activo/inactivo se cambia aparte, con cambiarActivo(). */
    public void actualizar(Plan plan) throws SQLException {
        String sql = "UPDATE planes SET nombre = ?, precio = ?, duracion_dias = ? WHERE id = ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, plan.getNombre());
            ps.setBigDecimal(2, plan.getPrecio());
            ps.setInt(3, plan.getDuracionDias());
            ps.setInt(4, plan.getId());
            ps.executeUpdate();
        }
    }

    /**
     * 07/09/2026: baja lógica (Inactivar/Reactivar en la pantalla de
     * Planes), no DELETE físico — igual que socios.eliminado. Un plan
     * inactivo deja de listarlo listarActivos() (así que no se puede
     * elegir para un cliente o pago nuevo), pero los clientes y pagos que
     * ya lo tenían asignado siguen viéndolo por su id sin problema.
     */
    public void cambiarActivo(int id, boolean activo) throws SQLException {
        String sql = "UPDATE planes SET activo = ? WHERE id = ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, activo ? 1 : 0);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private Plan mapear(ResultSet rs) throws SQLException {
        return new Plan(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getBigDecimal("precio"),
                rs.getInt("duracion_dias"),
                rs.getInt("activo") != 0
        );
    }
}
