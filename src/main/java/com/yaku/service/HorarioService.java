package com.yaku.service;

import com.yaku.estructuras.MatrizHorarios;
import com.yaku.model.Horario;
import com.yaku.repository.IHorarioRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * Horario de clases de cada alumno y ocupacion de la piscina.
 *
 * La {@link MatrizHorarios} ({@code int[6][4]}, 6 cupos por celda) se
 * RECALCULA desde la tabla {@code horarios}: se pone en cero y cada fila suma
 * un cupo en su celda (Base de datos → Objetos → Matriz). Las reglas de cupo se
 * validan contra la matriz antes de persistir.
 */
public class HorarioService {

    /** Desenlaces de guardar un horario; el texto lo pone la vista. */
    public enum Resultado { GUARDADO, CELDA_LLENA }

    /** Resultado de guardar: si fallo, la celda (dia, turno) que estaba llena. */
    public record Guardado(Resultado resultado, int dia, int turno) {}

    private final IHorarioRepository repositorio;
    private final MatrizHorarios matriz = new MatrizHorarios();

    public HorarioService(IHorarioRepository repositorio) {
        this.repositorio = repositorio;
        recalcular();
    }

    /** Vuelve a calcular la matriz desde la base de datos. O(filas de horarios). */
    public final void recalcular() {
        matriz.limpiar();
        for (Horario h : repositorio.listarTodos()) {   // transporte JDBC → matriz
            matriz.ocupar(h.dia(), h.turno());
        }
    }

    /** Matriz de ocupacion (solo lectura desde la vista). */
    public MatrizHorarios matriz() {
        return matriz;
    }

    /** Horario del alumno como matriz booleana 6x4 ({@code true} = asiste en ese turno). */
    public boolean[][] horarioDe(String estudianteId) {
        boolean[][] h = new boolean[MatrizHorarios.DIAS][MatrizHorarios.TURNOS];
        for (Horario x : repositorio.listarPorEstudiante(estudianteId)) {
            h[x.dia()][x.turno()] = true;
        }
        return h;
    }

    /**
     * Guarda el nuevo horario del alumno. Por cada celda que el alumno AGREGA
     * se consulta la matriz: si la celda ya tiene {@link MatrizHorarios#CUPOS_POR_TURNO}
     * alumnos no se guarda nada. Las celdas que ya tenia no cuentan dos veces.
     */
    public Guardado guardarHorario(String estudianteId, boolean[][] nuevo) {
        recalcular();
        boolean[][] actual = horarioDe(estudianteId);
        int cantidad = 0;
        for (int d = 0; d < MatrizHorarios.DIAS; d++) {
            for (int t = 0; t < MatrizHorarios.TURNOS; t++) {
                if (nuevo[d][t]) {
                    cantidad++;
                    if (!actual[d][t] && matriz.estaLlena(d, t)) {
                        return new Guardado(Resultado.CELDA_LLENA, d, t);
                    }
                }
            }
        }
        Horario[] turnos = new Horario[cantidad];
        int k = 0;
        for (int d = 0; d < MatrizHorarios.DIAS; d++) {
            for (int t = 0; t < MatrizHorarios.TURNOS; t++) {
                if (nuevo[d][t]) {
                    turnos[k++] = new Horario(estudianteId, d, t);
                }
            }
        }
        repositorio.reemplazarDe(estudianteId, turnos);
        recalcular();
        return new Guardado(Resultado.GUARDADO, -1, -1);
    }

    /** Fila de la matriz que corresponde a una fecha (0 = lunes), o -1 si es domingo. */
    public static int indiceDia(LocalDate fecha) {
        DayOfWeek d = fecha.getDayOfWeek();
        return d == DayOfWeek.SUNDAY ? -1 : d.getValue() - 1;
    }

    /** Ocupacion de los 4 turnos de hoy (recorrido de la fila del dia), o null si hoy no hay clases. */
    public int[] ocupacionDeHoy() {
        int dia = indiceDia(LocalDate.now());
        return dia < 0 ? null : matriz.filaDelDia(dia);
    }

    /**
     * Turnos de HOY del alumno (indices de columna), segun su horario; arreglo
     * vacio si hoy no le toca. Lo usa la recepcion como indicador informativo.
     */
    public int[] turnosDeHoy(String estudianteId) {
        int dia = indiceDia(LocalDate.now());
        if (dia < 0) {
            return new int[0];
        }
        List<Horario> todos = repositorio.listarPorEstudiante(estudianteId);   // transporte JDBC
        int n = 0;
        for (Horario h : todos) {
            if (h.dia() == dia) {
                n++;
            }
        }
        int[] r = new int[n];
        int k = 0;
        for (Horario h : todos) {
            if (h.dia() == dia) {
                r[k++] = h.turno();
            }
        }
        return r;
    }
}
