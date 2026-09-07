package com.gimnasio.dao;

import com.gimnasio.modelo.Pago;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PagoDAO {

    public Pago registrar(Pago pago) throws SQLException {
        String sql = "INSERT INTO pagos (socio_id, fecha_pago, monto, fecha_vencimiento, metodo_pago, plan_id, plan_nombre) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, pago.getSocioId());
            ps.setString(2, pago.getFechaPago().toString());
            ps.setBigDecimal(3, pago.getMonto());
            ps.setString(4, pago.getFechaVencimiento().toString());
            ps.setString(5, pago.getMetodoPago());
            ps.setInt(6, pago.getPlanId());
            ps.setString(7, pago.getPlanNombre());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    pago.setId(keys.getInt(1));
                }
            }
        }
        return pago;
    }

    /** Corrige un pago ya cargado (ej. el dueño se equivocó al tipear el monto o la fecha). */
    public void actualizar(Pago pago) throws SQLException {
        String sql = "UPDATE pagos SET fecha_pago = ?, monto = ?, fecha_vencimiento = ?, metodo_pago = ? "
                + "WHERE id = ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, pago.getFechaPago().toString());
            ps.setBigDecimal(2, pago.getMonto());
            ps.setString(3, pago.getFechaVencimiento().toString());
            ps.setString(4, pago.getMetodoPago());
            ps.setInt(5, pago.getId());
            ps.executeUpdate();
        }
    }

    /**
     * 07/09/2026: guarda en correcciones_pago los valores que tenía el pago
     * ANTES de corregirlo (ver RegistrarPagoController.editarPago), para no
     * perder silenciosamente el dato original cuando se pisa con actualizar().
     * Se llama siempre ANTES de actualizar(), con los valores de antes de
     * tocar el objeto Pago.
     */
    public void registrarCorreccion(int pagoId, LocalDate fechaPagoAnterior, BigDecimal montoAnterior,
                                     LocalDate fechaVencimientoAnterior, String metodoPagoAnterior) throws SQLException {
        String sql = "INSERT INTO correcciones_pago "
                + "(pago_id, fecha_pago_anterior, monto_anterior, fecha_vencimiento_anterior, metodo_pago_anterior) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, pagoId);
            ps.setString(2, fechaPagoAnterior.toString());
            ps.setBigDecimal(3, montoAnterior);
            ps.setString(4, fechaVencimientoAnterior.toString());
            ps.setString(5, metodoPagoAnterior);
            ps.executeUpdate();
        }
    }

    public List<Pago> listarPorSocio(int socioId) throws SQLException {
        String sql = "SELECT id, socio_id, fecha_pago, monto, fecha_vencimiento, metodo_pago, plan_id, plan_nombre "
                + "FROM pagos WHERE socio_id = ? ORDER BY fecha_pago DESC";
        List<Pago> pagos = new ArrayList<>();
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, socioId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pagos.add(mapear(rs));
                }
            }
        }
        return pagos;
    }

    /** El pago más reciente de cada socio: es el que define el próximo vencimiento. */
    public Optional<Pago> obtenerUltimoPago(int socioId) throws SQLException {
        String sql = "SELECT id, socio_id, fecha_pago, monto, fecha_vencimiento, metodo_pago, plan_id, plan_nombre "
                + "FROM pagos WHERE socio_id = ? ORDER BY fecha_vencimiento DESC LIMIT 1";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, socioId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * El último pago (fecha, monto, vencimiento) de cada socio, en una sola
     * consulta. Se usa para armar el listado general, las alertas y el
     * dashboard sin hacer una query por socio.
     */
    public Map<Integer, Pago> obtenerUltimosPagos() throws SQLException {
        // SQLite no tiene "DISTINCT ON" (es de PostgreSQL); se resuelve con
        // una función de ventana que numera los pagos de cada socio del más
        // reciente al más viejo, y nos quedamos solo con el número 1.
        String sql = "SELECT id, socio_id, fecha_pago, monto, fecha_vencimiento, metodo_pago, plan_id, plan_nombre FROM ("
                + "  SELECT id, socio_id, fecha_pago, monto, fecha_vencimiento, metodo_pago, plan_id, plan_nombre,"
                + "         ROW_NUMBER() OVER (PARTITION BY socio_id ORDER BY fecha_vencimiento DESC) AS orden"
                + "  FROM pagos"
                + ") WHERE orden = 1";
        Map<Integer, Pago> ultimosPagos = new HashMap<>();
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ultimosPagos.put(rs.getInt("socio_id"), mapear(rs));
            }
        }
        return ultimosPagos;
    }

    public BigDecimal calcularIngresosDelMes(YearMonth mes) throws SQLException {
        String sql = "SELECT COALESCE(SUM(monto), 0) AS total FROM pagos "
                + "WHERE fecha_pago >= ? AND fecha_pago < ?";
        try (Connection con = ConexionDB.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, mes.atDay(1).toString());
            ps.setString(2, mes.plusMonths(1).atDay(1).toString());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal("total");
            }
        }
    }

    private Pago mapear(ResultSet rs) throws SQLException {
        Pago pago = new Pago();
        pago.setId(rs.getInt("id"));
        pago.setSocioId(rs.getInt("socio_id"));
        pago.setFechaPago(java.time.LocalDate.parse(rs.getString("fecha_pago")));
        pago.setMonto(rs.getBigDecimal("monto"));
        pago.setFechaVencimiento(java.time.LocalDate.parse(rs.getString("fecha_vencimiento")));
        pago.setMetodoPago(rs.getString("metodo_pago"));
        pago.setPlanId(rs.getInt("plan_id"));
        pago.setPlanNombre(rs.getString("plan_nombre"));
        return pago;
    }
}
