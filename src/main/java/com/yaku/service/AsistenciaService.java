package com.yaku.service;

import com.yaku.estructuras.ColaRecepcion;
import com.yaku.estructuras.ListaDobleHistorial;
import com.yaku.estructuras.ListaEnlazadaAsistencias;
import com.yaku.model.RegistroAsistencia;
import com.yaku.model.Suscripcion;
import com.yaku.repository.IAsistenciaRepository;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Reglas de negocio de las asistencias.
 *
 * Decide cuando se puede registrar una asistencia (la suscripcion debe estar
 * ACTIVA y con clases disponibles), persiste el registro y consume una clase
 * delegando esa parte en {@link SuscripcionService}. No sabe si los datos van a
 * MySQL o a memoria, y nunca imprime: devuelve resultados para que lo haga la vista.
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

    /** Fila de espera de la recepcion (cola FIFO propia). Vive mientras dure la sesion. */
    private final ColaRecepcion<Llegada> filaRecepcion = new ColaRecepcion<>();

    private final IAsistenciaRepository repositorio;
    private final SuscripcionService suscripcionService;

    public AsistenciaService(IAsistenciaRepository repositorio, SuscripcionService suscripcionService) {
        this.repositorio = repositorio;
        this.suscripcionService = suscripcionService;
    }

    public Registro registrar(String estudianteId) {
        Suscripcion activa = suscripcionService.obtenerActiva(estudianteId);
        if (activa == null) {
            return new Registro(Resultado.SIN_SUSCRIPCION_ACTIVA, null, 0, false);
        }
        if (activa.getClasesRestantes() <= 0) {
            return new Registro(Resultado.SIN_CLASES, null, 0, false);
        }

        RegistroAsistencia asistencia = new RegistroAsistencia(
                0, estudianteId, LocalDate.now(), LocalTime.now().withNano(0));
        repositorio.guardar(asistencia);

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

    /**
     * Asistencias de hoy en una {@link ListaEnlazadaAsistencias}: se insertan
     * al final en el orden en que llegan de la base de datos (por id) y luego se
     * ordenan por hora con el ordenamiento por insercion propio de la lista.
     */
    public ListaEnlazadaAsistencias listarDelDia() {
        ListaEnlazadaAsistencias lista = new ListaEnlazadaAsistencias();
        for (RegistroAsistencia a : repositorio.listarPorFecha(LocalDate.now())) {
            lista.insertar(a);
        }
        lista.ordenarPorHora();
        return lista;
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
