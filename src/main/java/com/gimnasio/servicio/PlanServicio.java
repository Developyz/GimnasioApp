package com.gimnasio.servicio;

import com.gimnasio.dao.PlanDAO;
import com.gimnasio.modelo.Plan;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * 07/09/2026: reglas de negocio del catálogo de planes (alta, edición de
 * nombre/precio/duración, y baja lógica). Hasta ahora el dueño solo podía
 * cambiar un plan entrando a mano a la base de datos con una herramienta
 * externa — este era el ítem más grande de la auditoría de integridad y
 * reglas de negocio, así que se le dio su propia pantalla ("Planes y
 * precios", en Configuración → Administrar) en vez de mezclarlo dentro de
 * SocioServicio.
 *
 * "Inactivar" en vez de borrar, mismo criterio que SocioServicio.eliminarSocio:
 * un plan inactivo deja de poder elegirse para un cliente o pago nuevo,
 * pero los clientes y pagos que ya lo tenían asignado no se tocan — así
 * nunca se rompe la referencia histórica de un pago viejo con el plan con
 * el que se cobró.
 */
public class PlanServicio {

    private final PlanDAO planDAO = new PlanDAO();

    /** Todos los planes, activos e inactivos — para la pantalla de administración. */
    public List<Plan> listarTodos() throws SQLException {
        return planDAO.listarTodos();
    }

    /** Solo los planes activos — para elegir un plan al dar de alta un cliente o cargar un pago. */
    public List<Plan> listarActivos() throws SQLException {
        return planDAO.listarActivos();
    }

    public Plan crearPlan(String nombre, BigDecimal precio, int duracionDias) throws SQLException {
        validar(nombre, precio, duracionDias);
        Plan plan = new Plan(0, nombre.trim(), precio, duracionDias);
        return planDAO.insertar(plan);
    }

    public void actualizarPlan(int id, String nombre, BigDecimal precio, int duracionDias) throws SQLException {
        validar(nombre, precio, duracionDias);
        Plan plan = new Plan(id, nombre.trim(), precio, duracionDias);
        planDAO.actualizar(plan);
    }

    public void inactivarPlan(int id) throws SQLException {
        planDAO.cambiarActivo(id, false);
    }

    public void reactivarPlan(int id) throws SQLException {
        planDAO.cambiarActivo(id, true);
    }

    private void validar(String nombre, BigDecimal precio, int duracionDias) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del plan es obligatorio.");
        }
        if (precio == null || precio.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio tiene que ser mayor a cero.");
        }
        if (duracionDias <= 0) {
            throw new IllegalArgumentException("La duración tiene que ser mayor a cero días.");
        }
    }
}
