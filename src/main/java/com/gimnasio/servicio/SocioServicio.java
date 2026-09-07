package com.gimnasio.servicio;

import com.gimnasio.dao.PagoDAO;
import com.gimnasio.dao.PlanDAO;
import com.gimnasio.dao.SocioDAO;
import com.gimnasio.modelo.EstadoCuota;
import com.gimnasio.modelo.Pago;
import com.gimnasio.modelo.Plan;
import com.gimnasio.modelo.Socio;
import com.gimnasio.modelo.SocioConEstado;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reglas de negocio del sistema: acá vive el cálculo de estado de cuota
 * y los flujos de alta de socio y registro de pago. Ni la Vista ni el
 * DAO conocen esta lógica; solo la consultan a través de esta clase.
 */
public class SocioServicio {

    /** A partir de cuántos días antes del vencimiento se considera "por vencer". */
    private static final int DIAS_ALERTA_VENCIMIENTO = 7;

    private final SocioDAO socioDAO = new SocioDAO();
    private final PagoDAO pagoDAO = new PagoDAO();
    private final PlanDAO planDAO = new PlanDAO();

    /** Calcula el estado de una cuota a partir de su fecha de vencimiento. */
    public EstadoCuota calcularEstado(LocalDate fechaVencimiento) {
        if (fechaVencimiento == null) {
            return EstadoCuota.SIN_PAGOS;
        }
        LocalDate hoy = LocalDate.now();
        if (fechaVencimiento.isBefore(hoy)) {
            return EstadoCuota.VENCIDO;
        }
        long diasParaVencer = ChronoUnit.DAYS.between(hoy, fechaVencimiento);
        if (diasParaVencer <= DIAS_ALERTA_VENCIMIENTO) {
            return EstadoCuota.POR_VENCER;
        }
        return EstadoCuota.AL_DIA;
    }

    /** Listado completo de socios con su plan, vencimiento y estado ya calculados. */
    public List<SocioConEstado> listarSociosConEstado() throws SQLException {
        List<Socio> socios = socioDAO.listarTodos();
        return combinarConEstado(socios);
    }

    public List<SocioConEstado> buscarSociosConEstado(String textoBusqueda) throws SQLException {
        List<Socio> socios = socioDAO.buscar(textoBusqueda);
        return combinarConEstado(socios);
    }

    /** Igual que listarSociosConEstado(), pero solo trae a quienes están por vencer o vencidos. */
    public List<SocioConEstado> listarAlertas() throws SQLException {
        List<SocioConEstado> todos = listarSociosConEstado();
        List<SocioConEstado> alertas = new ArrayList<>();
        for (SocioConEstado sce : todos) {
            if (sce.getEstado() == EstadoCuota.POR_VENCER || sce.getEstado() == EstadoCuota.VENCIDO) {
                alertas.add(sce);
            }
        }
        return alertas;
    }

    private List<SocioConEstado> combinarConEstado(List<Socio> socios) throws SQLException {
        Map<Integer, Pago> ultimosPagos = pagoDAO.obtenerUltimosPagos();
        List<Plan> planes = planDAO.listarTodos();

        List<SocioConEstado> resultado = new ArrayList<>();
        for (Socio socio : socios) {
            Pago ultimoPago = ultimosPagos.get(socio.getId());
            LocalDate vencimiento = ultimoPago != null ? ultimoPago.getFechaVencimiento() : null;
            BigDecimal ultimoMonto = ultimoPago != null ? ultimoPago.getMonto() : null;
            Plan plan = planes.stream()
                    .filter(p -> p.getId() == socio.getPlanId())
                    .findFirst()
                    .orElse(null);
            resultado.add(new SocioConEstado(socio, plan, vencimiento, ultimoMonto, calcularEstado(vencimiento)));
        }
        return resultado;
    }

    /** Da de alta a un socio nuevo junto con su primer pago, en un solo paso. */
    public Socio registrarAltaConPrimerPago(Socio socio, BigDecimal monto, String metodoPago, int meses)
            throws SQLException {
        Socio creado = socioDAO.crear(socio);
        registrarPago(creado.getId(), socio.getPlanId(), monto, metodoPago, meses);
        return creado;
    }

    /**
     * Registra un pago para un socio ya existente. El vencimiento nuevo se
     * calcula sumando la duración del plan (multiplicada por la cantidad de
     * meses que cubre este pago) a la fecha de hoy. La cantidad de meses la
     * elige quien carga el pago —no se adivina a partir del monto— para no
     * calcular mal cuando hay un descuento o un monto que no es exacto.
     *
     * El plan elegido acá pasa a ser el plan "actual" del socio (se guarda
     * en socios.plan_id), sea el mismo que ya tenía o uno distinto — así,
     * si un cliente cambia de plan al renovar, el cambio queda reflejado en
     * el listado de Clientes y no se queda pegado al plan viejo (bug
     * detectado 30/08/2026). El pago en sí también guarda con qué plan se
     * hizo (pagos.plan_id), para que el historial no pierda ese dato aunque
     * el socio cambie de plan más adelante.
     */
    public Pago registrarPago(int socioId, int planId, BigDecimal monto, String metodoPago, int meses)
            throws SQLException {
        if (meses < 1) {
            throw new IllegalArgumentException("La cantidad de meses tiene que ser al menos 1 (recibido: " + meses + ")");
        }
        Plan plan = planDAO.obtenerPorId(planId)
                .orElseThrow(() -> new IllegalArgumentException("El plan indicado no existe (id=" + planId + ")"));

        LocalDate fechaPago = LocalDate.now();
        LocalDate fechaVencimiento = fechaPago.plusDays((long) plan.getDuracionDias() * meses);

        Pago pago = new Pago(socioId, fechaPago, monto, fechaVencimiento, metodoPago, planId, plan.getNombre());
        Pago registrado = pagoDAO.registrar(pago);
        socioDAO.actualizarPlan(socioId, planId);
        return registrado;
    }

    public Optional<Socio> obtenerSocio(int id) throws SQLException {
        return socioDAO.obtenerPorId(id);
    }

    public void actualizarSocio(Socio socio) throws SQLException {
        socioDAO.actualizar(socio);
    }

    /**
     * 07/09/2026: baja lógica, no DELETE físico — el socio deja de
     * aparecer en los listados, pero su historial de pagos se conserva
     * (antes esto era un DELETE con ON DELETE CASCADE que borraba todo
     * junto; ver auditoría de integridad y reglas de negocio).
     */
    public void eliminarSocio(int id) throws SQLException {
        socioDAO.eliminar(id);
    }

    public List<Pago> historialDePagos(int socioId) throws SQLException {
        return pagoDAO.listarPorSocio(socioId);
    }

    /**
     * 07/09/2026: corrige un pago ya cargado (ej. el dueño se equivocó al
     * tipear el monto o la fecha), dejando registrado en correcciones_pago
     * qué tenía ANTES de la corrección — para no perder ese dato en
     * silencio (ver RegistrarPagoController.editarPago, que arma los
     * valores "anteriores" antes de sobreescribir el objeto pago).
     */
    public void corregirPago(Pago pago, LocalDate fechaPagoAnterior, BigDecimal montoAnterior,
                              LocalDate fechaVencimientoAnterior, String metodoPagoAnterior) throws SQLException {
        pagoDAO.registrarCorreccion(pago.getId(), fechaPagoAnterior, montoAnterior,
                fechaVencimientoAnterior, metodoPagoAnterior);
        pagoDAO.actualizar(pago);
    }

    public List<Plan> listarPlanes() throws SQLException {
        return planDAO.listarTodos();
    }

    /**
     * 07/09/2026: solo los planes activos — para los combos de "elegir un
     * plan" al dar de alta un cliente o cargar un pago (listarPlanes()
     * sigue trayendo todos, activos e inactivos, porque a esa lista
     * también la usa FichaClienteVistaController para poder mostrar el
     * nombre de un plan viejo en pagos históricos).
     */
    public List<Plan> listarPlanesActivos() throws SQLException {
        return planDAO.listarActivos();
    }

    /** Un plan puntual por id, activo o no — para no perder de vista el plan actual de un cliente al editarlo. */
    public Optional<Plan> obtenerPlan(int id) throws SQLException {
        return planDAO.obtenerPorId(id);
    }
}
