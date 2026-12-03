package com.yaku.estructuras;

/**
 * Ocupacion semanal de la piscina implementada como un ARREGLO BIDIMENSIONAL
 * {@code int[6][4]}: cuantos cupos estan tomados en cada dia y turno.
 *
 * <ul>
 *   <li>Filas (indice {@code dia}, 0..5): Lunes, Martes, Miercoles, Jueves,
 *       Viernes y Sabado.</li>
 *   <li>Columnas (indice {@code turno}, 0..3): los cuatro turnos de clase.</li>
 *   <li>Celda {@code cupos[dia][turno]}: alumnos inscritos en ese horario, de
 *       0 a {@link #CUPOS_POR_TURNO} (la piscina tiene 6 carriles, un alumno
 *       por carril).</li>
 * </ul>
 *
 * <p>Por que una matriz: el horario de la academia es una tabla de tamaño fijo
 * (dias × turnos). Con la matriz, saber si una celda esta llena es un acceso
 * directo O(1) ({@code cupos[dia][turno]}), la ocupacion de un dia es el
 * recorrido de UNA FILA y la de un turno en la semana el recorrido de UNA
 * COLUMNA.</p>
 *
 * <p>En Yaku, {@code HorarioService} la recalcula desde la tabla
 * {@code horarios} (cada fila suma un cupo en su celda). La usan el dialogo
 * "Horario" de Estudiantes (cupos libres por celda; celda llena bloqueada), el
 * panel "Ocupacion de hoy" de Inicio (fila del dia y turno mas lleno) y la
 * recepcion (si al alumno le corresponde turno hoy).</p>
 */
public class MatrizHorarios {

    /** Numero de filas (dias de lunes a sabado). */
    public static final int DIAS = 6;
    /** Numero de columnas (turnos por dia). */
    public static final int TURNOS = 4;
    /** Capacidad de cada celda: carriles de la piscina. */
    public static final int CUPOS_POR_TURNO = 6;

    /** Nombres de las filas, en el orden de los indices. */
    public static final String[] NOMBRES_DIAS =
            {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};
    /** Nombres de las columnas, en el orden de los indices. */
    public static final String[] NOMBRES_TURNOS =
            {"07:00–08:00", "09:00–10:00", "16:00–17:00", "18:00–19:00"};

    private final int[][] cupos = new int[DIAS][TURNOS];

    /**
     * Ocupa un cupo en {@code (dia, turno)} si la celda no esta llena. O(1).
     * @return true si se ocupo; false si la celda ya tenia {@link #CUPOS_POR_TURNO}.
     * @throws IndexOutOfBoundsException si dia o turno estan fuera de rango.
     */
    public boolean ocupar(int dia, int turno) {
        validar(dia, turno);
        if (cupos[dia][turno] >= CUPOS_POR_TURNO) {
            return false;
        }
        cupos[dia][turno]++;
        return true;
    }

    /**
     * Libera un cupo de {@code (dia, turno)}. O(1).
     * @return true si habia algun cupo ocupado.
     */
    public boolean liberar(int dia, int turno) {
        validar(dia, turno);
        if (cupos[dia][turno] == 0) {
            return false;
        }
        cupos[dia][turno]--;
        return true;
    }

    /** Cupos ocupados en la celda. O(1). */
    public int ocupados(int dia, int turno) {
        validar(dia, turno);
        return cupos[dia][turno];
    }

    /** Cupos libres en la celda. O(1). */
    public int libres(int dia, int turno) {
        return CUPOS_POR_TURNO - ocupados(dia, turno);
    }

    /** true si la celda no admite mas alumnos. O(1). */
    public boolean estaLlena(int dia, int turno) {
        return ocupados(dia, turno) >= CUPOS_POR_TURNO;
    }

    /** Copia de la FILA de un dia (ocupacion de sus 4 turnos). O(TURNOS). */
    public int[] filaDelDia(int dia) {
        validar(dia, 0);
        int[] fila = new int[TURNOS];
        for (int t = 0; t < TURNOS; t++) {
            fila[t] = cupos[dia][t];
        }
        return fila;
    }

    /**
     * Recorrido POR FILAS: para cada dia (fila externa) se suman sus turnos
     * (columna interna). O(DIAS × TURNOS).
     * @return arreglo de 6 posiciones con los cupos ocupados de cada dia.
     */
    public int[] ocupacionPorDia() {
        int[] ocupacion = new int[DIAS];
        for (int d = 0; d < DIAS; d++) {
            for (int t = 0; t < TURNOS; t++) {
                ocupacion[d] += cupos[d][t];
            }
        }
        return ocupacion;
    }

    /**
     * Recorrido POR COLUMNAS: para cada turno (columna externa) se suman los
     * cupos de los 6 dias (fila interna). O(DIAS × TURNOS).
     * @return arreglo de 4 posiciones con los cupos ocupados de cada turno en la semana.
     */
    public int[] ocupacionPorTurno() {
        int[] ocupacion = new int[TURNOS];
        for (int t = 0; t < TURNOS; t++) {
            for (int d = 0; d < DIAS; d++) {
                ocupacion[t] += cupos[d][t];
            }
        }
        return ocupacion;
    }

    /**
     * Turno mas lleno de la semana: recorre las columnas y se queda con la de
     * mayor suma (en empate, la primera). O(DIAS × TURNOS).
     * @return indice del turno, o -1 si la matriz esta vacia.
     */
    public int turnoMasLleno() {
        int[] porTurno = ocupacionPorTurno();
        int mejor = -1;
        int maximo = 0;
        for (int t = 0; t < TURNOS; t++) {
            if (porTurno[t] > maximo) {
                maximo = porTurno[t];
                mejor = t;
            }
        }
        return mejor;
    }

    /** Total de cupos ocupados (recorrido completo). */
    public int totalOcupados() {
        int total = 0;
        for (int d = 0; d < DIAS; d++) {
            for (int t = 0; t < TURNOS; t++) {
                total += cupos[d][t];
            }
        }
        return total;
    }

    /** Pone todas las celdas en 0. */
    public void limpiar() {
        for (int d = 0; d < DIAS; d++) {
            for (int t = 0; t < TURNOS; t++) {
                cupos[d][t] = 0;
            }
        }
    }

    private void validar(int dia, int turno) {
        if (dia < 0 || dia >= DIAS) {
            throw new IndexOutOfBoundsException("Dia fuera de rango (0.." + (DIAS - 1) + "): " + dia);
        }
        if (turno < 0 || turno >= TURNOS) {
            throw new IndexOutOfBoundsException("Turno fuera de rango (0.." + (TURNOS - 1) + "): " + turno);
        }
    }
}
