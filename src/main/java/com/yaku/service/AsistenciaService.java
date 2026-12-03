package com.yaku.service;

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

    /**
     * Registra la asistencia de hoy del alumno si tiene una suscripcion ACTIVA
     * con clases: la persiste, la inserta en la lista del dia y descuenta una
     * clase. La invoca la recepcion al atender al siguiente de la fila.
     */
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

    /**
     * Resumen del historial de un alumno.
     *
     * @param asistencias    nodos de la lista doble (clases tomadas).
     * @param clasesAbonadas total de clases compradas: {@code saldo + asistencias}.
     *                       Es exacto porque la unica forma de consumir una clase
     *                       es registrar una asistencia, y anularla la devuelve.
     * @param saldo          clases restantes de la suscripcion (consulta al AVL).
     */
    public record ResumenHistorial(int asistencias, int clasesAbonadas, int saldo) {}

    /** Resumen del historial ya cargado en la lista doble. O(log n) por la consulta al AVL. */
    public ResumenHistorial resumen(ListaDobleHistorial historial) {
        Suscripcion s = suscripcionService.obtenerSuscripcion(historial.getEstudianteId());
        int saldo = s == null ? 0 : s.getClasesRestantes();
        return new ResumenHistorial(historial.tamanio(), saldo + historial.tamanio(), saldo);
    }
}
