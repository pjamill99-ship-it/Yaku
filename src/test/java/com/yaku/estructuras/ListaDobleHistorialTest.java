package com.yaku.estructuras;

import com.yaku.model.RegistroAsistencia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Lista doblemente enlazada · ListaDobleHistorial")
class ListaDobleHistorialTest {

    private ListaDobleHistorial h;

    private static RegistroAsistencia r(int id, int dia) {
        return new RegistroAsistencia(id, "EST001", LocalDate.of(2026, 12, dia), LocalTime.of(9, 0));
    }

    private static int[] ids(RegistroAsistencia[] arr) {
        int[] r = new int[arr.length];
        for (int i = 0; i < arr.length; i++) {
            r[i] = arr[i].getId();
        }
        return r;
    }

    @BeforeEach
    void preparar() {
        h = new ListaDobleHistorial("EST001");
        h.insertarAlFinal(r(1, 1));
        h.insertarAlFinal(r(2, 2));
        h.insertarAlFinal(r(3, 3));
    }

    @Test
    @DisplayName("Insertar al final y recorrer en ambos sentidos || insertar ids 1, 2, 3 || adelante [1,2,3] y atras [3,2,1]")
    void recorridos() {
        assertEquals(3, h.tamanio());
        assertArrayEquals(new int[]{1, 2, 3}, ids(h.recorrerAdelante()));
        assertArrayEquals(new int[]{3, 2, 1}, ids(h.recorrerAtras()));
    }

    @Test
    @DisplayName("Avanzar con cursor || cursor en 1, avanzar() x3 || 2, 3 y el tercer avance devuelve false (sigue en 3)")
    void avanzar() {
        assertEquals(1, h.actual().getId());
        assertTrue(h.avanzar());
        assertEquals(2, h.actual().getId());
        assertTrue(h.avanzar());
        assertFalse(h.avanzar());
        assertEquals(3, h.actual().getId());
        assertEquals(3, h.posicionActual());
    }

    @Test
    @DisplayName("Retroceder con cursor || irAlFinal() y retroceder() x3 || 2, 1 y el tercer retroceso devuelve false")
    void retroceder() {
        h.irAlFinal();
        assertTrue(h.retroceder());
        assertEquals(2, h.actual().getId());
        assertTrue(h.retroceder());
        assertFalse(h.retroceder());
        assertEquals(1, h.actual().getId());
        assertFalse(h.tieneAnterior());
    }

    @Test
    @DisplayName("Ir al inicio / al final || irAlFinal() e irAlInicio() || actual = 3 (pos. 3) y luego 1 (pos. 1)")
    void extremos() {
        h.irAlFinal();
        assertEquals(3, h.actual().getId());
        assertEquals(3, h.posicionActual());
        h.irAlInicio();
        assertEquals(1, h.actual().getId());
        assertEquals(1, h.posicionActual());
    }

    @Test
    @DisplayName("Historial vacio || actual(), avanzar(), retroceder() en lista nueva || null, false, false y recorridos vacios")
    void vacia() {
        ListaDobleHistorial vacia = new ListaDobleHistorial("EST009");
        assertTrue(vacia.estaVacia());
        assertNull(vacia.actual());
        assertFalse(vacia.avanzar());
        assertFalse(vacia.retroceder());
        assertEquals(0, vacia.recorrerAdelante().length);
        assertEquals(0, vacia.recorrerAtras().length);
        assertEquals(0, vacia.posicionActual());
    }
}
