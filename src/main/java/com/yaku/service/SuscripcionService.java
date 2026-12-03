package com.yaku.service;

import com.yaku.estructuras.ArbolAVLSuscripciones;
import com.yaku.estructuras.ColaPrioridadRenovaciones;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Suscripcion;
import com.yaku.repository.ISuscripcionRepository;

import java.time.LocalDate;

/**
 * Reglas de negocio de las suscripciones (saldo de clases prepagadas).
 *
 * Cada estudiante tiene un unico saldo. Las clases se abonan por paquetes y se
 * acumulan; no vencen. Esta clase depende solo de {@link ISuscripcionRepository}
 * y nunca imprime.
 *
 * <h2>Indice de saldos (AVL)</h2>
 * Al construirse carga todas las suscripciones en un
 * {@link ArbolAVLSuscripciones} cuya clave es el codigo del alumno
 * (Base de datos → Objetos → AVL). Desde ese momento las consultas
 * ({@link #obtenerSuscripcion}, {@link #obtenerActiva}, {@link #listarTodas})
 * se resuelven en el arbol en O(log n) y la base de datos solo se usa para
 * persistir: cada alta, abono, consumo de clase o cancelacion se guarda en la
 * BD y se refleja en el AVL.
 */
public class SuscripcionService {

    /** Desenlaces posibles de una cancelacion; el texto lo pone la vista. */
    public enum ResultadoCancelacion { CANCELADA, NO_EXISTE, YA_CANCELADA }

    /**
     * Abono realizado, con lo necesario para deshacerlo: si la suscripcion se
     * creo con este abono y el estado que tenia antes.
     */
    public record Abono(Suscripcion suscripcion, boolean creada, EstadoSuscripcion estadoAnterior,
                        int clasesAbonadas) {}

    /** Umbral de clases por debajo del cual una suscripcion se considera con saldo bajo. */
    public static final int UMBRAL_SALDO_BAJO = 3;

    private final ISuscripcionRepository repositorio;
    private final MaquinaEstadosSuscripcion maquina = new MaquinaEstadosSuscripcion();

    /** Indice en memoria de los saldos, por codigo de alumno (arbol AVL). */
    private final ArbolAVLSuscripciones indiceSaldos = new ArbolAVLSuscripciones();

    public SuscripcionService(ISuscripcionRepository repositorio) {
        this.repositorio = repositorio;
        // Los codigos son correlativos: se cargan en orden ascendente, el caso
        // que degeneraria un ABB comun y que el AVL corrige con rotaciones.
        reconstruirIndice(ISuscripcionRepository.Orden.CODIGO_ASCENDENTE);
    }

    // ---- Indice de saldos (AVL) --------------------------------------------

    /**
     * Vacia el AVL y lo vuelve a cargar insertando las suscripciones en el
     * orden en que las entrega la base de datos (codigo ascendente,
     * descendente o por fecha de inicio). El registro de rotaciones se
     * reinicia, de modo que muestra las rotaciones de esta carga.
     * @return cuantas rotaciones se aplicaron durante la carga.
     */
    public int reconstruirIndice(ISuscripcionRepository.Orden orden) {
        indiceSaldos.limpiar();
        indiceSaldos.limpiarLog();
        for (Suscripcion s : repositorio.listarOrdenadas(orden)) {   // transporte JDBC
            indiceSaldos.insertar(s.getEstudianteId(), s);
        }
        return indiceSaldos.logRotaciones().length;
    }

    /** Indice AVL de saldos (solo lectura), para dibujarlo en Suscripciones. */
    public ArbolAVLSuscripciones indiceSaldos() {
        return indiceSaldos;
    }

    /** Inserta o reemplaza la suscripcion en el AVL tras persistirla. */
    private void sincronizar(Suscripcion s) {
        indiceSaldos.insertar(s.getEstudianteId(), s);
    }

    /** Suscripcion del estudiante en cualquier estado, o null: busqueda en el AVL, O(log n). */
    public Suscripcion obtenerSuscripcion(String estudianteId) {
        return indiceSaldos.buscar(estudianteId);
    }

    /** Suscripcion ACTIVA con clases disponibles (consulta al AVL), o null. */
    public Suscripcion obtenerActiva(String estudianteId) {
        Suscripcion s = indiceSaldos.buscar(estudianteId);
        return (s != null && s.getEstado() == EstadoSuscripcion.ACTIVA && s.getClasesRestantes() > 0) ? s : null;
    }

    /** Todas las suscripciones (cualquier estado) ordenadas por codigo: inorden del AVL. */
    public Suscripcion[] listarTodas() {
        return indiceSaldos.valoresEnOrden();
    }

    // ---- Operaciones -------------------------------------------------------

    /**
     * Agrega clases al saldo del estudiante, creando la suscripcion si no existe
     * (o reactivandola si estaba agotada/cancelada). Devuelve la suscripcion actualizada.
     */
    public Suscripcion abonar(String estudianteId, int clases) {
        return registrarAbono(estudianteId, clases).suscripcion();
    }

    /**
     * Igual que {@link #abonar}, pero devuelve el {@link Abono} para que la
     * vista apile su reversion en el deshacer.
     */
    public Abono registrarAbono(String estudianteId, int clases) {
        if (clases <= 0) {
            throw new IllegalArgumentException("Se debe abonar al menos una clase");
        }
        Suscripcion s = indiceSaldos.buscar(estudianteId);
        boolean creada = s == null;
        EstadoSuscripcion anterior = creada ? null : s.getEstado();
        if (creada) {
            s = new Suscripcion(0, estudianteId, clases, LocalDate.now(), EstadoSuscripcion.ACTIVA);
            repositorio.guardar(s);          // asigna el id generado
        } else {
            s.setClasesRestantes(s.getClasesRestantes() + clases);
            cambiarEstado(s, EstadoSuscripcion.ACTIVA);
            repositorio.actualizar(s);
        }
        sincronizar(s);
        return new Abono(s, creada, anterior, clases);
    }

    /**
     * Deshace un abono: resta las clases abonadas y, si el saldo vuelve a 0,
     * restaura el estado previo (AGOTADA o CANCELADA). Si la suscripcion se
     * habia creado con ese abono, se elimina (de la BD y del AVL).
     * @throws IllegalStateException si ya se usaron clases de ese abono.
     */
    public void deshacerAbono(Abono abono) {
        Suscripcion s = indiceSaldos.buscar(abono.suscripcion().getEstudianteId());
        if (s == null) {
            return;
        }
        int saldo = s.getClasesRestantes() - abono.clasesAbonadas();
        if (saldo < 0) {
            throw new IllegalStateException("No se puede deshacer el abono de " + s.getEstudianteId()
                    + ": ya se usaron clases de ese abono (saldo actual " + s.getClasesRestantes() + ").");
        }
        if (abono.creada() && saldo == 0) {
            repositorio.eliminar(s.getId());
            indiceSaldos.eliminar(s.getEstudianteId());
            return;
        }
        s.setClasesRestantes(saldo);
        if (saldo == 0 && abono.estadoAnterior() != null) {
            cambiarEstado(s, abono.estadoAnterior());
        }
        repositorio.actualizar(s);
        sincronizar(s);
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
        sincronizar(activa);
        return agotada;
    }

    /**
     * Devuelve una clase al saldo (anulacion de una asistencia). Si la
     * suscripcion estaba AGOTADA vuelve a ACTIVA (arista AGOTADA → ACTIVA del
     * grafo). Una suscripcion CANCELADA no recupera saldo.
     * @return true si se devolvio la clase.
     */
    public boolean devolverClase(String estudianteId) {
        Suscripcion s = indiceSaldos.buscar(estudianteId);
        if (s == null || s.getEstado() == EstadoSuscripcion.CANCELADA) {
            return false;
        }
        s.setClasesRestantes(s.getClasesRestantes() + 1);
        cambiarEstado(s, EstadoSuscripcion.ACTIVA);
        repositorio.actualizar(s);
        sincronizar(s);
        return true;
    }

    /** Cancela la suscripcion del estudiante y anula su saldo de clases. */
    public ResultadoCancelacion cancelar(String estudianteId) {
        Suscripcion s = indiceSaldos.buscar(estudianteId);
        if (s == null) {
            return ResultadoCancelacion.NO_EXISTE;
        }
        if (s.getEstado() == EstadoSuscripcion.CANCELADA) {
            return ResultadoCancelacion.YA_CANCELADA;
        }
        cambiarEstado(s, EstadoSuscripcion.CANCELADA);
        s.setClasesRestantes(0);
        repositorio.actualizar(s);
        sincronizar(s);
        return ResultadoCancelacion.CANCELADA;
    }

    /**
     * Renovaciones pendientes: recorre el AVL y encola en una
     * {@link ColaPrioridadRenovaciones} las suscripciones no canceladas con
     * {@code clasesRestantes <= UMBRAL_SALDO_BAJO} (incluye las AGOTADA). Al
     * desencolar salen de la mas urgente (menos clases; a igual saldo, la
     * AGOTADA) a la menos urgente. Reemplaza al antiguo {@code stream().sorted()}.
     */
    public ColaPrioridadRenovaciones renovacionesPendientes() {
        ColaPrioridadRenovaciones cola = new ColaPrioridadRenovaciones();
        for (Suscripcion s : indiceSaldos.valoresEnOrden()) {
            if (s.getEstado() != EstadoSuscripcion.CANCELADA
                    && s.getClasesRestantes() <= UMBRAL_SALDO_BAJO) {
                cola.encolar(s);
            }
        }
        return cola;
    }

    // ---- Maquina de estados (grafo) ----------------------------------------

    /** Estados a los que puede pasar la suscripcion desde su estado actual. */
    public EstadoSuscripcion[] siguientesEstados(EstadoSuscripcion estado) {
        return maquina.siguientes(estado);
    }

    /**
     * true si el grafo de estados tiene la arista {@code estado -> CANCELADA};
     * la pantalla Suscripciones lo usa para habilitar el boton "Cancelar".
     */
    public boolean puedeCancelarse(Suscripcion s) {
        return s != null && s.getEstado() != EstadoSuscripcion.CANCELADA
                && maquina.puedeTransicionar(s.getEstado(), EstadoSuscripcion.CANCELADA);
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
