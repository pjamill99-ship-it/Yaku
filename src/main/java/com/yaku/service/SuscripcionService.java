package com.yaku.service;

import com.yaku.estructuras.CatalogoPaquetes;
import com.yaku.estructuras.ColaPrioridadRenovaciones;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Paquete;
import com.yaku.model.Suscripcion;
import com.yaku.repository.ISuscripcionRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Reglas de negocio de las suscripciones (saldo de clases prepagadas).
 *
 * Cada estudiante tiene un unico saldo. Las clases se abonan por paquetes y se
 * acumulan; no vencen. Esta clase no sabe si los datos van a base de datos o a
 * memoria —depende solo de {@link ISuscripcionRepository}— y nunca imprime.
 */
public class SuscripcionService {

    /** Desenlaces posibles de una cancelacion; el texto lo pone la vista. */
    public enum ResultadoCancelacion { CANCELADA, NO_EXISTE, YA_CANCELADA }

    /** Umbral de clases por debajo del cual una suscripcion se considera con saldo bajo. */
    public static final int UMBRAL_SALDO_BAJO = 3;

    private final ISuscripcionRepository repositorio;
    private final MaquinaEstadosSuscripcion maquina = new MaquinaEstadosSuscripcion();

    /** Catalogo de paquetes (arreglo propio de capacidad fija) que usan todas las vistas. */
    private CatalogoPaquetes catalogo = CatalogoPaquetes.estandar();

    public SuscripcionService(ISuscripcionRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Agrega clases al saldo del estudiante, creando la suscripcion si no existe
     * (o reactivandola si estaba agotada/cancelada). Devuelve la suscripcion actualizada.
     */
    public Suscripcion abonar(String estudianteId, int clases) {
        Suscripcion s = repositorio.buscarPorEstudiante(estudianteId);
        if (s == null) {
            s = new Suscripcion(0, estudianteId, clases, LocalDate.now(), EstadoSuscripcion.ACTIVA);
            repositorio.guardar(s);
        } else {
            s.setClasesRestantes(s.getClasesRestantes() + clases);
            cambiarEstado(s, EstadoSuscripcion.ACTIVA);
            repositorio.actualizar(s);
        }
        return s;
    }

    // ---- Catalogo de paquetes (arreglo) -----------------------------------

    /** Catalogo vigente; las vistas lo recorren y lo administran (insertar/actualizar/eliminar). */
    public CatalogoPaquetes catalogo() {
        return catalogo;
    }

    /** Paquetes promocionales de temporada que se pueden importar al catalogo. */
    public static CatalogoPaquetes promocionesDeTemporada() {
        CatalogoPaquetes promo = new CatalogoPaquetes(4);
        promo.insertar(new Paquete("Verano 16", 16, 144.0));   // S/ 9.00 por clase
        promo.insertar(new Paquete("Verano 30", 30, 225.0));   // S/ 7.50 por clase
        promo.insertar(new Paquete("Estandar 24", 24, 200.0)); // ya existe: no se duplica
        return promo;
    }

    /**
     * Fusiona el catalogo vigente con las promociones de temporada (sin
     * duplicar nombres) y lo reemplaza por el resultado.
     * @return cuantos paquetes nuevos se agregaron.
     */
    public int importarPromociones() {
        int antes = catalogo.tamanio();
        catalogo = catalogo.fusionar(promocionesDeTemporada());
        return catalogo.tamanio() - antes;
    }

    /** Suscripcion del estudiante en cualquier estado, o null si no tiene. */
    public Suscripcion obtenerSuscripcion(String estudianteId) {
        return repositorio.buscarPorEstudiante(estudianteId);
    }

    /** Todas las suscripciones existentes (cualquier estado). */
    public List<Suscripcion> listarTodas() {
        return repositorio.listarTodas();
    }

    /** Suscripcion ACTIVA con clases disponibles, o null. */
    public Suscripcion obtenerActiva(String estudianteId) {
        Suscripcion s = repositorio.buscarPorEstudiante(estudianteId);
        return (s != null && s.getEstado() == EstadoSuscripcion.ACTIVA && s.getClasesRestantes() > 0) ? s : null;
    }

    /**
     * Consume una clase de la suscripcion y la persiste.
     * @return true si la suscripcion quedo AGOTADA tras el consumo.
     */
    public boolean registrarUsoClase(Suscripcion activa) {
        int nuevas = activa.getClasesRestantes() - 1;
        activa.setClasesRestantes(nuevas);
        boolean agotada = nuevas <= 0;
        if (agotada) {
            cambiarEstado(activa, EstadoSuscripcion.AGOTADA);
        }
        repositorio.actualizar(activa);
        return agotada;
    }

    /**
     * Suscripciones con saldo bajo que conviene renovar: las no canceladas con
     * {@code clasesRestantes <= UMBRAL_SALDO_BAJO} (incluye las AGOTADA).
     *
     * Se filtran con un recorrido simple y se encolan en una
     * {@link ColaPrioridadRenovaciones} (min-heap por clases restantes), de modo
     * que al desencolar salen de la mas urgente (menos clases) a la menos urgente.
     */
    public ColaPrioridadRenovaciones listarConSaldoBajo() {
        ColaPrioridadRenovaciones cola = new ColaPrioridadRenovaciones();
        for (Suscripcion s : repositorio.listarTodas()) {
            if (s.getEstado() != EstadoSuscripcion.CANCELADA
                    && s.getClasesRestantes() <= UMBRAL_SALDO_BAJO) {
                cola.encolar(s);
            }
        }
        return cola;
    }

    /** Cancela la suscripcion del estudiante y anula su saldo de clases. */
    public ResultadoCancelacion cancelar(String estudianteId) {
        Suscripcion s = repositorio.buscarPorEstudiante(estudianteId);
        if (s == null) {
            return ResultadoCancelacion.NO_EXISTE;
        }
        if (s.getEstado() == EstadoSuscripcion.CANCELADA) {
            return ResultadoCancelacion.YA_CANCELADA;
        }
        cambiarEstado(s, EstadoSuscripcion.CANCELADA);
        s.setClasesRestantes(0);
        repositorio.actualizar(s);
        return ResultadoCancelacion.CANCELADA;
    }

    /** Estados a los que puede pasar la suscripcion desde su estado actual. */
    public EstadoSuscripcion[] siguientesEstados(EstadoSuscripcion estado) {
        return maquina.siguientes(estado);
    }

    /** Maquina de estados (grafo dirigido), para mostrarla en la vista de estructuras. */
    public MaquinaEstadosSuscripcion maquinaEstados() {
        return maquina;
    }

    /**
     * Aplica un cambio de estado validandolo contra la maquina de estados (grafo).
     * Un cambio no permitido es un error de programacion, no una entrada de usuario.
     */
    private void cambiarEstado(Suscripcion s, EstadoSuscripcion nuevo) {
        EstadoSuscripcion actual = s.getEstado();
        if (!maquina.puedeTransicionar(actual, nuevo)) {
            throw new IllegalStateException(
                    "Transicion de estado no permitida: " + actual + " -> " + nuevo);
        }
        s.setEstado(nuevo);
    }
}
