package com.gimnasio.dao;

import com.gimnasio.modelo.Plan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlanDAO {

    public List<Plan> listarTodos() throws SQLException {
        String sql = "SELECT id, nombre, precio, duracion_dias FROM planes ORDER BY nombre";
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
        String sql = "SELECT id, nombre, precio, duracion_dias FROM planes WHERE id = ?";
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

    private Plan mapear(ResultSet rs) throws SQLException {
        return new Plan(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getBigDecimal("precio"),
                rs.getInt("duracion_dias")
        );
    }
}
