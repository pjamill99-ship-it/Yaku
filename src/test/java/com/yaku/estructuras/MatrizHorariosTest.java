package com.yaku.estructuras;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Arreglo bidimensional · MatrizHorarios (int[6][4], 6 cupos por celda)")
class MatrizHorariosTest {

    private MatrizHorarios m;

    @BeforeEach
    void preparar() {
        m = new MatrizHorarios();
    }

    @Test
    @DisplayName("Ocupar cupos || 3 alumnos en lunes 07:00 (0,0) || ocupados 3, libres 3, la celda no esta llena")
    void ocupar() {
        assertTrue(m.ocupar(0, 0));
        assertTrue(m.ocupar(0, 0));
        assertTrue(m.ocupar(0, 0));
        assertEquals(3, m.ocupados(0, 0));
        assertEquals(3, m.libres(0, 0));
        assertFalse(m.estaLlena(0, 0));
    }

    @Test
    @DisplayName("Celda llena || 7 alumnos en sabado 18:00 (5,3) || los 6 primeros entran, el 7.o devuelve false y la celda queda llena")
    void celdaLlena() {
        for (int i = 0; i < MatrizHorarios.CUPOS_POR_TURNO; i++) {
            assertTrue(m.ocupar(5, 3));
        }
        assertFalse(m.ocupar(5, 3));
        assertTrue(m.estaLlena(5, 3));
        assertEquals(0, m.libres(5, 3));
    }

    @Test
    @DisplayName("Liberar cupo || ocupar (2,1) dos veces y liberar tres veces || true, true, false; queda en 0")
    void liberar() {
        m.ocupar(2, 1);
        m.ocupar(2, 1);
        assertTrue(m.liberar(2, 1));
        assertTrue(m.liberar(2, 1));
        assertFalse(m.liberar(2, 1));
        assertEquals(0, m.ocupados(2, 1));
    }

    @Test
    @DisplayName("Recorrido por fila (dia) || lunes: 2 en turno 0, 1 en turno 3 || filaDelDia(0) = [2,0,0,1]; ocupacionPorDia()[0] = 3")
    void recorridoPorFila() {
        m.ocupar(0, 0);
        m.ocupar(0, 0);
        m.ocupar(0, 3);
        assertArrayEquals(new int[]{2, 0, 0, 1}, m.filaDelDia(0));
        assertArrayEquals(new int[]{3, 0, 0, 0, 0, 0}, m.ocupacionPorDia());
    }

    @Test
    @DisplayName("Recorrido por columna y turno mas lleno || turno 3 en lunes, martes y viernes; turno 1 en jueves || ocupacionPorTurno = [0,1,0,3]; turnoMasLleno = 3; total 4")
    void recorridoPorColumna() {
        m.ocupar(0, 3);
        m.ocupar(1, 3);
        m.ocupar(4, 3);
        m.ocupar(3, 1);
        assertArrayEquals(new int[]{0, 1, 0, 3}, m.ocupacionPorTurno());
        assertEquals(3, m.turnoMasLleno());
        assertEquals(4, m.totalOcupados());
    }

    @Test
    @DisplayName("Matriz vacia y limpiar || matriz nueva; ocupar y limpiar() || turnoMasLleno -1, total 0, todas las celdas en 0")
    void vaciaYLimpiar() {
        assertEquals(-1, m.turnoMasLleno());
        m.ocupar(1, 1);
        m.limpiar();
        assertEquals(0, m.totalOcupados());
        assertEquals(-1, m.turnoMasLleno());
    }

    @Test
    @DisplayName("Indices fuera de rango || ocupar(6,0), ocupar(0,4), filaDelDia(-1) || IndexOutOfBoundsException")
    void fueraDeRango() {
        assertThrows(IndexOutOfBoundsException.class, () -> m.ocupar(6, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> m.ocupar(0, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> m.filaDelDia(-1));
    }
}
