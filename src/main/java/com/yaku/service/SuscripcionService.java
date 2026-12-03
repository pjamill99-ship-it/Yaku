package com.yaku.service;

import com.yaku.estructuras.ArbolAVLSuscripciones;
import com.yaku.estructuras.CatalogoPaquetes;
import com.yaku.estructuras.ColaPrioridadRenovaciones;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Paquete;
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

    /** Umbral de clases por debajo del cual una suscripcion se considera con saldo bajo. */
    public static final int UMBRAL_SALDO_BAJO = 3;

    private final ISuscripcionRepository repositorio;
    private final MaquinaEstadosSuscripcion maquina = new MaquinaEstadosSuscripcion();

    /** Catalogo de paquetes (arreglo propio de capacidad fija) que usan todas las vistas. */
    private CatalogoPaquetes catalogo = CatalogoPaquetes.estandar();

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
        Suscripcion s = indiceSaldos.buscar(estudianteId);
        if (s == null) {
            s = new Suscripcion(0, estudianteId, clases, LocalDate.now(), EstadoSuscripcion.ACTIVA);
            repositorio.guardar(s);          // asigna el id generado
        } else {
            s.setClasesRestantes(s.getClasesRestantes() + clases);
            cambiarEstado(s, EstadoSuscripcion.ACTIVA);
            repositorio.actualizar(s);
        }
        sincronizar(s);
        return s;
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
     * Suscripciones con saldo bajo que conviene renovar: las no canceladas con
     * {@code clasesRestantes <= UMBRAL_SALDO_BAJO} (incluye las AGOTADA),
     * encoladas en una {@link ColaPrioridadRenovaciones}.
     */
    public ColaPrioridadRenovaciones listarConSaldoBajo() {
        ColaPrioridadRenovaciones cola = new ColaPrioridadRenovaciones();
        for (Suscripcion s : indiceSaldos.valoresEnOrden()) {
            if (s.getEstado() != EstadoSuscripcion.CANCELADA
                    && s.getClasesRestantes() <= UMBRAL_SALDO_BAJO) {
                cola.encolar(s);
            }
        }
        return cola;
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
