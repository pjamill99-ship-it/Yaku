package com.yaku.estructuras;

/**
 * Horario semanal de carriles de la piscina implementado como un ARREGLO
 * BIDIMENSIONAL (matriz) {@code String[6][4]}.
 *
 * <ul>
 *   <li>Filas (indice {@code dia}, 0..5): Lunes, Martes, Miercoles, Jueves,
 *       Viernes y Sabado.</li>
 *   <li>Columnas (indice {@code turno}, 0..3): cuatro turnos del dia.</li>
 *   <li>Cada celda guarda el id del estudiante al que se reservo el carril en
 *       ese dia/turno, o {@code null} si esta libre.</li>
 * </ul>
 *
 * <p>Acceso a una celda: {@code celdas[dia][turno]}, O(1). Los recorridos por
 * filas ({@link #ocupacionPorDia}) y por columnas ({@link #ocupacionPorTurno})
 * visitan las 6x4 = 24 celdas: O(filas x columnas).</p>
 *
 * <p>En Yaku la matriz se carga desde la tabla {@code carriles} al iniciar y se
 * muestra como una grilla 6x4 en la pestana Asistencias.</p>
 */
public class MatrizCarriles {

    /** Numero de filas (dias de lunes a sabado). */
    public static final int DIAS = 6;
    /** Numero de columnas (turnos por dia). */
    public static final int TURNOS = 4;

    /** Nombres de las filas, en el orden de los indices. */
    public static final String[] NOMBRES_DIAS =
            {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};
    /** Nombres de las columnas, en el orden de los indices. */
    public static final String[] NOMBRES_TURNOS =
            {"07:00–08:00", "09:00–10:00", "16:00–17:00", "18:00–19:00"};

    private final String[][] celdas = new String[DIAS][TURNOS];

    /**
     * Reserva el carril de {@code (dia, turno)} para el estudiante.
     * @return true si se asigno; false si la celda ya estaba ocupada.
     * @throws IndexOutOfBoundsException si dia o turno estan fuera de rango.
     */
    public boolean asignar(int dia, int turno, String estudianteId) {
        validar(dia, turno);
        if (estudianteId == null || estudianteId.isBlank()) {
            throw new IllegalArgumentException("El id del estudiante es obligatorio");
        }
        if (celdas[dia][turno] != null) {
            return false;
        }
        celdas[dia][turno] = estudianteId;
        return true;
    }

    /**
     * Libera el carril de {@code (dia, turno)}.
     * @return el id que ocupaba la celda, o null si ya estaba libre.
     * @throws IndexOutOfBoundsException si dia o turno estan fuera de rango.
     */
    public String liberar(int dia, int turno) {
        validar(dia, turno);
        String anterior = celdas[dia][turno];
        celdas[dia][turno] = null;
        return anterior;
    }

    /**
     * Consulta la celda {@code (dia, turno)}: O(1).
     * @return el id del estudiante, o null si el carril esta libre.
     * @throws IndexOutOfBoundsException si dia o turno estan fuera de rango.
     */
    public String consultar(int dia, int turno) {
        validar(dia, turno);
        return celdas[dia][turno];
    }

    /** @return true si el carril de {@code (dia, turno)} esta libre. */
    public boolean estaLibre(int dia, int turno) {
        return consultar(dia, turno) == null;
    }

    /**
     * Recorre UNA fila y devuelve los indices de los turnos libres de ese dia.
     * Se hacen dos pasadas: la primera cuenta los libres (para dimensionar el
     * arreglo resultado) y la segunda los copia. O(TURNOS).
     */
    public int[] turnosLibresDelDia(int dia) {
        validar(dia, 0);
        int libres = 0;
        for (int t = 0; t < TURNOS; t++) {
            if (celdas[dia][t] == null) {
                libres++;
            }
        }
        int[] resultado = new int[libres];
        int k = 0;
        for (int t = 0; t < TURNOS; t++) {
            if (celdas[dia][t] == null) {
                resultado[k++] = t;
            }
        }
        return resultado;
    }

    /**
     * Recorrido POR FILAS: para cada dia (fila externa) se recorren sus turnos
     * (columna interna) y se cuentan las celdas ocupadas.
     * @return arreglo de 6 posiciones con los carriles ocupados de cada dia.
     */
    public int[] ocupacionPorDia() {
        int[] ocupacion = new int[DIAS];
        for (int d = 0; d < DIAS; d++) {
            for (int t = 0; t < TURNOS; t++) {
                if (celdas[d][t] != null) {
                    ocupacion[d]++;
                }
            }
        }
        return ocupacion;
    }

    /**
     * Recorrido POR COLUMNAS: para cada turno (columna externa) se recorren
     * los dias (fila interna) y se cuentan las celdas ocupadas.
     * @return arreglo de 4 posiciones con los carriles ocupados de cada turno.
     */
    public int[] ocupacionPorTurno() {
        int[] ocupacion = new int[TURNOS];
        for (int t = 0; t < TURNOS; t++) {
            for (int d = 0; d < DIAS; d++) {
                if (celdas[d][t] != null) {
                    ocupacion[t]++;
                }
            }
        }
        return ocupacion;
    }

    /** Total de celdas ocupadas (recorrido completo de la matriz). */
    public int totalOcupados() {
        int total = 0;
        for (int d = 0; d < DIAS; d++) {
            for (int t = 0; t < TURNOS; t++) {
                if (celdas[d][t] != null) {
                    total++;
                }
            }
        }
        return total;
    }

    /** Cuantas celdas tiene reservadas un estudiante (recorrido completo). */
    public int contarAsignaciones(String estudianteId) {
        int total = 0;
        for (int d = 0; d < DIAS; d++) {
            for (int t = 0; t < TURNOS; t++) {
                if (estudianteId != null && estudianteId.equals(celdas[d][t])) {
                    total++;
                }
            }
        }
        return total;
    }

    /** Deja todas las celdas libres. */
    public void limpiar() {
        for (int d = 0; d < DIAS; d++) {
            for (int t = 0; t < TURNOS; t++) {
                celdas[d][t] = null;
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
