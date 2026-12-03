package com.yaku.service;

import com.yaku.estructuras.ColaRecepcion;
import com.yaku.estructuras.ListaDobleHistorial;
import com.yaku.estructuras.ListaEnlazadaAsistencias;
import com.yaku.model.RegistroAsistencia;
import com.yaku.model.Suscripcion;
import com.yaku.repository.IAsistenciaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.function.Function;

/**
 * Reglas de negocio de las asistencias.
 *
 * Decide cuando se puede registrar una asistencia (la suscripcion debe estar
 * ACTIVA y con clases disponibles), persiste el registro y consume una clase
 * delegando esa parte en {@link SuscripcionService}. Nunca imprime: devuelve
 * resultados para que lo haga la vista.
 *
 * <h2>Asistencias del dia (lista enlazada)</h2>
 * Mantiene las asistencias de hoy en una {@link ListaEnlazadaAsistencias}
 * (implementacion del TAD {@code TAD_GestionAsistencia}): se carga desde la BD
 * al iniciar (o al cambiar de dia), cada registro nuevo se inserta al final y
 * cada anulacion se elimina por id. La tabla "Registradas hoy" la recorre en
 * el orden elegido (hora, alumno o id), que se aplica con el ordenamiento
 * propio de la lista, sin Comparator.
 */
public class AsistenciaService {

    /** Desenlaces posibles de un registro, sin texto: el texto lo pone la vista. */
    public enum Resultado { REGISTRADA, SIN_SUSCRIPCION_ACTIVA, SIN_CLASES }

    /** Resultado de registrar: que paso y, si se registro, el detalle. */
    public record Registro(Resultado resultado, RegistroAsistencia asistencia,
                           int clasesRestantes, boolean agotada) {}

    /** Un alumno esperando en la fila de recepcion y la hora en que llego. */
    public record Llegada(String estudianteId, LocalTime hora) {}

    /** Desenlaces de la llegada de un alumno a la recepcion. */
    public enum ResultadoLlegada { EN_COLA, YA_EN_COLA }

    /** Resultado de atender al siguiente de la fila: a quien y que paso al registrarlo. */
    public record Atencion(Llegada llegada, Registro registro) {}

    /** Criterios de orden de la tabla "Registradas hoy". */
    public enum Orden { HORA, ALUMNO, ID }

    /**
     * Resultado de anular una asistencia: el registro anulado (null si no
     * existia) y si se devolvio la clase a la suscripcion. Sirve para deshacer.
     */
    public record Anulacion(RegistroAsistencia registro, boolean claseDevuelta) {}

    /** Asistencias de hoy (lista enlazada propia) y la fecha a la que corresponden. */
    private ListaEnlazadaAsistencias delDia;
    private LocalDate fechaDelDia;
    private Orden orden = Orden.HORA;
    /** Clave de orden por alumno (codigo → "apellido nombre"); la provee la vista. */
    private Function<String, String> claveAlumno = codigo -> codigo;

    /** Fila de espera de la recepcion (cola FIFO propia). Vive mientras dure la sesion. */
    private final ColaRecepcion<Llegada> filaRecepcion = new ColaRecepcion<>();

    private final IAsistenciaRepository repositorio;
    private final SuscripcionService suscripcionService;

    public AsistenciaService(IAsistenciaRepository repositorio, SuscripcionService suscripcionService) {
        this.repositorio = repositorio;
        this.suscripcionService = suscripcionService;
        cargarDelDia();
    }

    /** BD → objetos → lista enlazada: inserta al final las asistencias de hoy y aplica el orden vigente. */
    private void cargarDelDia() {
        fechaDelDia = LocalDate.now();
        delDia = new ListaEnlazadaAsistencias();
        for (RegistroAsistencia a : repositorio.listarPorFecha(fechaDelDia)) {   // transporte JDBC
            delDia.insertar(a);
        }
        reordenar();
    }

    /** Si cambio el dia desde la ultima carga, se recarga la lista. */
    private void verificarDia() {
        if (!LocalDate.now().equals(fechaDelDia)) {
            cargarDelDia();
        }
    }

    private void reordenar() {
        switch (orden) {
            case HORA -> delDia.ordenarPorHora();
            case ALUMNO -> delDia.ordenarPorAlumno(claveAlumno);
            case ID -> delDia.ordenarPorId();
        }
    }

    public Registro registrar(String estudianteId) {
        Suscripcion activa = suscripcionService.obtenerActiva(estudianteId);
        if (activa == null) {
            return new Registro(Resultado.SIN_SUSCRIPCION_ACTIVA, null, 0, false);
        }
        if (activa.getClasesRestantes() <= 0) {
            return new Registro(Resultado.SIN_CLASES, null, 0, false);
        }

        verificarDia();
        RegistroAsistencia asistencia = new RegistroAsistencia(
                0, estudianteId, LocalDate.now(), LocalTime.now().withNano(0));
        repositorio.guardar(asistencia);
        delDia.insertar(asistencia);     // insercion al final, O(1)
        reordenar();

        // Solo tras guardar con exito se consume la clase.
        boolean agotada = suscripcionService.registrarUsoClase(activa);
        return new Registro(Resultado.REGISTRADA, asistencia, activa.getClasesRestantes(), agotada);
    }

    // ---- Recepcion (cola FIFO) ----------------------------------------------

    /**
     * "Llega alumno": lo encola al final de la fila de espera (enqueue), salvo
     * que ya este esperando (busqueda secuencial en la cola).
     */
    public ResultadoLlegada llegaAlumno(String estudianteId) {
        if (filaRecepcion.contiene(l -> l.estudianteId().equals(estudianteId))) {
            return ResultadoLlegada.YA_EN_COLA;
        }
        filaRecepcion.enqueue(new Llegada(estudianteId, LocalTime.now().withNano(0)));
        return ResultadoLlegada.EN_COLA;
    }

    /**
     * "Atender siguiente": desencola al primero de la fila (dequeue) y registra
     * su asistencia con {@link #registrar}, que valida la suscripcion y
     * descuenta una clase.
     * @return la atencion realizada, o null si no hay nadie esperando.
     */
    public Atencion atenderSiguiente() {
        if (filaRecepcion.estaVacia()) {
            return null;
        }
        Llegada llegada = filaRecepcion.dequeue();
        return new Atencion(llegada, registrar(llegada.estudianteId()));
    }

    /** Alumnos en espera, del frente al final (no modifica la cola). */
    public Llegada[] filaDeEspera() {
        return filaRecepcion.recorrer(Llegada[]::new);
    }

    /** Cantidad de alumnos esperando. */
    public int enEspera() {
        return filaRecepcion.tamanio();
    }

    // ---- Asistencias del dia (lista enlazada) -------------------------------

    /** Lista de asistencias de hoy en el orden vigente (la vista solo la recorre). */
    public ListaEnlazadaAsistencias asistenciasDeHoy() {
        verificarDia();
        return delDia;
    }

    /** Orden vigente de la lista del dia. */
    public Orden ordenDelDia() {
        return orden;
    }

    /**
     * Reordena la lista del dia con su ordenamiento por insercion propio.
     * @param claveAlumno para {@link Orden#ALUMNO}: codigo → clave de orden
     *                    (p. ej. "apellido nombre"); se ignora en los demas.
     */
    public void ordenarDelDia(Orden nuevoOrden, Function<String, String> claveAlumno) {
        this.orden = nuevoOrden;
        if (claveAlumno != null) {
            this.claveAlumno = claveAlumno;
        }
        verificarDia();
        reordenar();
    }

    /** Busqueda secuencial en la lista del dia por codigo de alumno. O(n). */
    public RegistroAsistencia[] buscarHoyPorAlumno(String estudianteId) {
        verificarDia();
        return delDia.buscarPorEstudiante(estudianteId);
    }

    /**
     * Anula una asistencia de hoy: la borra de la BD y de la lista enlazada
     * (eliminacion por id: se "puentea" el nodo) y devuelve la clase a la
     * suscripcion (si estaba AGOTADA vuelve a ACTIVA).
     * @return la anulacion (con {@code registro == null} si no existia).
     */
    public Anulacion anular(int idAsistencia) {
        verificarDia();
        RegistroAsistencia r = delDia.buscarPorId(idAsistencia);
        if (r == null) {
            return new Anulacion(null, false);
        }
        repositorio.eliminar(idAsistencia);
        delDia.eliminarPorId(idAsistencia);
        boolean devuelta = suscripcionService.devolverClase(r.getEstudianteId());
        return new Anulacion(r, devuelta);
    }

    /**
     * Deshace una anulacion: vuelve a registrar la asistencia con su fecha y
     * hora originales y, si al anular se habia devuelto la clase, la consume
     * otra vez.
     * @throws IllegalStateException si la clase ya no se puede consumir (el
     *         alumno ya no tiene saldo activo); en ese caso no se cambia nada.
     */
    public void deshacerAnulacion(Anulacion anulacion) {
        RegistroAsistencia original = anulacion.registro();
        Suscripcion activa = null;
        if (anulacion.claseDevuelta()) {
            activa = suscripcionService.obtenerActiva(original.getEstudianteId());
            if (activa == null) {
                throw new IllegalStateException("No se puede deshacer la anulación: "
                        + original.getEstudianteId() + " ya no tiene saldo activo para volver a descontar la clase.");
            }
        }
        RegistroAsistencia copia = new RegistroAsistencia(0, original.getEstudianteId(),
                original.getFecha(), original.getHora());
        repositorio.guardar(copia);
        verificarDia();
        if (copia.getFecha().equals(fechaDelDia)) {
            delDia.insertar(copia);
            reordenar();
        }
        if (activa != null) {
            suscripcionService.registrarUsoClase(activa);
        }
    }

    /**
     * Historial completo de un alumno en una {@link ListaDobleHistorial}
     * (de la asistencia mas antigua a la mas reciente), con el cursor ubicado
     * en la ultima para empezar a navegar hacia atras.
     */
    public ListaDobleHistorial historialDe(String estudianteId) {
        ListaDobleHistorial historial = new ListaDobleHistorial(estudianteId);
        for (RegistroAsistencia a : repositorio.listarPorEstudiante(estudianteId)) {
            historial.insertarAlFinal(a);
        }
        historial.irAlFinal();
        return historial;
    }
}
