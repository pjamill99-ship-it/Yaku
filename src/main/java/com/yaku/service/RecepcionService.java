package com.yaku.service;

import com.yaku.estructuras.ColaRecepcion;

import java.time.LocalTime;

/**
 * Fila de recepcion de la piscina sobre una COLA FIFO propia
 * ({@link ColaRecepcion}).
 *
 * <p>Por que una cola: los alumnos se atienden en el MISMO orden en que llegan
 * (el primero en llegar es el primero en registrar su asistencia). La cola da
 * exactamente esa politica con enqueue/dequeue en O(1) y permite consultar al
 * siguiente ({@code frente}) sin sacarlo.</p>
 *
 * <ul>
 *   <li>"Llego" → {@link #llega}: {@code enqueue}, salvo que el alumno ya este
 *       en la fila (busqueda secuencial recorriendo la cola).</li>
 *   <li>"Atender siguiente" → {@link #atenderSiguiente}: {@code dequeue} y
 *       registro de la asistencia con {@link AsistenciaService#registrar}. Si
 *       el alumno no tiene saldo o suscripcion sale igual de la fila (la vista
 *       lo deriva a abonar).</li>
 *   <li>"Siguiente en fila" → {@link #siguiente}: {@code frente} (peek).</li>
 * </ul>
 *
 * La fila vive en memoria y no se persiste: se reinicia cada dia (al cerrar la
 * aplicacion). Toda asistencia entra por aqui; no hay registro directo.
 */
public class RecepcionService {

    /** Un alumno esperando en la fila y la hora en que llego. */
    public record Llegada(String estudianteId, LocalTime hora) {}

    /** Desenlaces de la llegada de un alumno. */
    public enum ResultadoLlegada { EN_FILA, YA_EN_FILA }

    /** Resultado de atender al siguiente: a quien y que paso al registrar su asistencia. */
    public record Atencion(Llegada llegada, AsistenciaService.Registro registro) {}

    private final ColaRecepcion<Llegada> fila = new ColaRecepcion<>();
    private final AsistenciaService asistencias;
    private final HorarioService horarios;

    public RecepcionService(AsistenciaService asistencias, HorarioService horarios) {
        this.asistencias = asistencias;
        this.horarios = horarios;
    }

    /** "Llego": encola al alumno al final de la fila, salvo que ya este esperando. O(n). */
    public ResultadoLlegada llega(String estudianteId) {
        if (estaEnFila(estudianteId)) {
            return ResultadoLlegada.YA_EN_FILA;
        }
        fila.enqueue(new Llegada(estudianteId, LocalTime.now().withNano(0)));
        return ResultadoLlegada.EN_FILA;
    }

    /** Busqueda secuencial en la cola (sin modificarla). O(n). */
    public boolean estaEnFila(String estudianteId) {
        return fila.contiene(l -> l.estudianteId().equals(estudianteId));
    }

    /**
     * "Atender siguiente": saca al primero de la fila (dequeue) y registra su
     * asistencia, que valida la suscripcion y descuenta una clase.
     * @return la atencion, o null si la fila esta vacia.
     */
    public Atencion atenderSiguiente() {
        if (fila.estaVacia()) {
            return null;
        }
        Llegada llegada = fila.dequeue();
        return new Atencion(llegada, asistencias.registrar(llegada.estudianteId()));
    }

    /** Siguiente en ser atendido (frente de la cola, sin sacarlo), o null si la fila esta vacia. O(1). */
    public Llegada siguiente() {
        return fila.estaVacia() ? null : fila.frente();
    }

    /** La fila en orden de llegada (recorrido del frente al final). O(n). */
    public Llegada[] filaEnOrden() {
        return fila.recorrer(Llegada[]::new);
    }

    public int enFila() {
        return fila.tamanio();
    }

    public boolean estaVacia() {
        return fila.estaVacia();
    }

    /**
     * Turnos que el alumno tiene HOY segun su horario (indicador informativo:
     * no bloquea la atencion).
     */
    public int[] turnosDeHoy(String estudianteId) {
        return horarios.turnosDeHoy(estudianteId);
    }
}
