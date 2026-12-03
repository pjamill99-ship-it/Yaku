package com.yaku.estructuras;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Matriz · MatrizCarriles")
class MatrizCarrilesTest {

    private MatrizCarriles m;

    @BeforeEach
    void preparar() {
        m = new MatrizCarriles();
    }

    @Test
    @DisplayName("Asignar carril || asignar(0, 1, 'EST001') en matriz vacia || true y consultar(0,1) = 'EST001'")
    void asignarYConsultar() {
        assertTrue(m.asignar(0, 1, "EST001"));
        assertEquals("EST001", m.consultar(0, 1));
        assertFalse(m.estaLibre(0, 1));
    }

    @Test
    @DisplayName("Asignar celda ocupada || asignar(0,1,'EST002') sobre celda de EST001 || false y la celda conserva EST001")
    void asignarOcupada() {
        m.asignar(0, 1, "EST001");
        assertFalse(m.asignar(0, 1, "EST002"));
        assertEquals("EST001", m.consultar(0, 1));
    }

    @Test
    @DisplayName("Liberar carril || liberar(0,1) con EST001 y luego liberar(0,1) otra vez || devuelve 'EST001' y luego null")
    void liberar() {
        m.asignar(0, 1, "EST001");
        assertEquals("EST001", m.liberar(0, 1));
        assertNull(m.consultar(0, 1));
        assertNull(m.liberar(0, 1));
    }

    @Test
    @DisplayName("Turnos libres del dia || Lunes con turnos 0 y 2 ocupados || [1, 3]")
    void turnosLibres() {
        m.asignar(0, 0, "EST001");
        m.asignar(0, 2, "EST002");
        assertArrayEquals(new int[]{1, 3}, m.turnosLibresDelDia(0));
        assertArrayEquals(new int[]{0, 1, 2, 3}, m.turnosLibresDelDia(5));
    }

    @Test
    @DisplayName("Recorrido por filas y por columnas || (0,0),(0,2),(3,2) ocupadas || porDia=[2,0,0,1,0,0] y porTurno=[1,0,2,0]")
    void ocupacion() {
        m.asignar(0, 0, "EST001");
        m.asignar(0, 2, "EST002");
        m.asignar(3, 2, "EST001");
        assertArrayEquals(new int[]{2, 0, 0, 1, 0, 0}, m.ocupacionPorDia());
        assertArrayEquals(new int[]{1, 0, 2, 0}, m.ocupacionPorTurno());
        assertEquals(3, m.totalOcupados());
        assertEquals(2, m.contarAsignaciones("EST001"));
    }

    @Test
    @DisplayName("Matriz fuera de rango || asignar(6,0), consultar(0,4), liberar(-1,0) || IndexOutOfBoundsException")
    void fueraDeRango() {
        assertThrows(IndexOutOfBoundsException.class, () -> m.asignar(6, 0, "EST001"));
        assertThrows(IndexOutOfBoundsException.class, () -> m.consultar(0, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> m.liberar(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> m.turnosLibresDelDia(9));
    }

    @Test
    @DisplayName("Matriz vacia || ocupacionPorDia() en matriz nueva || seis ceros y 0 ocupados")
    void vacia() {
        assertArrayEquals(new int[6], m.ocupacionPorDia());
        assertEquals(0, m.totalOcupados());
    }
}
