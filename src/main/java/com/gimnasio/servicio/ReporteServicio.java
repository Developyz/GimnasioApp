package com.gimnasio.servicio;

import com.gimnasio.dao.PagoDAO;
import com.gimnasio.dao.SocioDAO;
import com.gimnasio.modelo.Socio;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;

/**
 * Números resumidos para el dashboard y la pantalla de reportes.
 */
public class ReporteServicio {

    private final SocioDAO socioDAO = new SocioDAO();
    private final PagoDAO pagoDAO = new PagoDAO();

    public BigDecimal ingresosDelMes(YearMonth mes) throws SQLException {
        return pagoDAO.calcularIngresosDelMes(mes);
    }

    public long contarSociosActivos() throws SQLException {
        return contarPorEstado("activo");
    }

    public long contarSociosInactivos() throws SQLException {
        return contarPorEstado("inactivo");
    }

    private long contarPorEstado(String estado) throws SQLException {
        List<Socio> socios = socioDAO.listarTodos();
        return socios.stream().filter(s -> estado.equalsIgnoreCase(s.getEstado())).count();
    }
}
