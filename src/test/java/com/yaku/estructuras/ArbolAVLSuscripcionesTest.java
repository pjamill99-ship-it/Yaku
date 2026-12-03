package com.yaku.estructuras;

import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Suscripcion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Arbol AVL · ArbolAVLSuscripciones")
class ArbolAVLSuscripcionesTest {

    private ArbolAVLSuscripciones avl;

    @BeforeEach
    void preparar() {
        avl = new ArbolAVLSuscripciones();
    }

    private void insertarTodas(int... claves) {
        for (int c : claves) {
            avl.insertar(c, new Suscripcion(c, "EST" + c, c, LocalDate.of(2026, 1, 1), EstadoSuscripcion.ACTIVA));
        }
    }

    /** |FE| <= 1 en cada nodo, alturas correctas e inorden estrictamente creciente. */
    private void verificarInvariante() {
        assertTrue(avl.estaBalanceado(), "algun nodo tiene |FE| > 1");
        int[] in = avl.inorden();
        for (int i = 1; i < in.length; i++) {
            assertTrue(in[i - 1] < in[i], "inorden no ordenado");
        }
        for (int c : in) {
            assertTrue(Math.abs(avl.factorEquilibrio(c)) <= 1, "FE fuera de rango en " + c);
        }
    }

    @Test
    @DisplayName("Inserciones ascendentes (caso RR) || insertar 10,20,30,40,50 || rotaciones simples izquierda en 10 y 30; |FE|<=1; inorden [10..50]; raiz 20")
    void ascendentes() {
        insertarTodas(10, 20, 30, 40, 50);
        verificarInvariante();
        assertArrayEquals(new int[]{10, 20, 30, 40, 50}, avl.inorden());
        assertArrayEquals(new int[]{20, 10, 40, 30, 50}, avl.preorden());
        assertArrayEquals(new String[]{"Rotación simple izquierda en nodo 10",
                "Rotación simple izquierda en nodo 30"}, avl.logRotaciones());
        assertEquals(3, avl.altura());
    }

    @Test
    @DisplayName("Inserciones descendentes (caso LL) || insertar 50,40,30 || 'Rotación simple derecha en nodo 50'; raiz 40; |FE|<=1")
    void descendentes() {
        insertarTodas(50, 40, 30);
        verificarInvariante();
        assertArrayEquals(new int[]{40, 30, 50}, avl.preorden());
        assertArrayEquals(new String[]{"Rotación simple derecha en nodo 50"}, avl.logRotaciones());
    }

    @Test
    @DisplayName("Rotacion doble izquierda-derecha (caso LR) || insertar 30,10,20 || una rotacion doble LR en 30; raiz 20; |FE|<=1")
    void casoLR() {
        insertarTodas(30, 10, 20);
        verificarInvariante();
        assertArrayEquals(new int[]{20, 10, 30}, avl.preorden());
        assertEquals(1, avl.logRotaciones().length);
        assertTrue(avl.logRotaciones()[0].startsWith("Rotación doble izquierda-derecha en nodo 30"));
    }

    @Test
    @DisplayName("Rotacion doble derecha-izquierda (caso RL) || insertar 10,30,20 || una rotacion doble RL en 10; raiz 20; |FE|<=1")
    void casoRL() {
        insertarTodas(10, 30, 20);
        verificarInvariante();
        assertArrayEquals(new int[]{20, 10, 30}, avl.preorden());
        assertTrue(avl.logRotaciones()[0].startsWith("Rotación doble derecha-izquierda en nodo 10"));
    }

    @Test
    @DisplayName("Secuencia grande ordenada || insertar 1..1000 en orden ascendente || |FE|<=1 en todo nodo y altura <= 1.44·log2(1001) (≈14)")
    void secuenciaGrande() {
        for (int i = 1; i <= 1000; i++) {
            avl.insertar(i, null);
        }
        verificarInvariante();
        assertEquals(1000, avl.tamanio());
        assertTrue(avl.altura() <= 14, "altura " + avl.altura());
    }

    @Test
    @DisplayName("Eliminacion con rebalanceo || arbol 20,10,30,40 y eliminar(10) || 'Rotación simple izquierda en nodo 20'; inorden [20,30,40]; |FE|<=1")
    void eliminarConRebalanceo() {
        insertarTodas(20, 10, 30, 40);
        avl.limpiarLog();
        assertTrue(avl.eliminar(10));
        verificarInvariante();
        assertArrayEquals(new int[]{20, 30, 40}, avl.inorden());
        assertArrayEquals(new String[]{"Rotación simple izquierda en nodo 20"}, avl.logRotaciones());
        assertEquals(3, avl.tamanio());
    }

    @Test
    @DisplayName("Eliminacion de nodo con dos hijos e inexistente || 1..15 y eliminar 8 (raiz), 4, 12 y 99 || true x3, false; |FE|<=1 tras cada paso")
    void eliminarVarios() {
        for (int i = 1; i <= 15; i++) {
            avl.insertar(i, null);
        }
        assertTrue(avl.eliminar(8));
        verificarInvariante();
        assertTrue(avl.eliminar(4));
        verificarInvariante();
        assertTrue(avl.eliminar(12));
        verificarInvariante();
        assertFalse(avl.eliminar(99));
        assertEquals(12, avl.tamanio());
        assertNull(avl.buscar(8));
    }

    @Test
    @DisplayName("Busqueda existente e inexistente || buscar(30) y buscar(35) en 10..50 || suscripcion de EST30 y null")
    void buscar() {
        insertarTodas(10, 20, 30, 40, 50);
        assertEquals("EST30", avl.buscar(30).getEstudianteId());
        assertNull(avl.buscar(35));
        assertFalse(avl.contiene(35));
    }

    @Test
    @DisplayName("Recorridos inorden, preorden, postorden y valores || 10..50 || in [10,20,30,40,50], post [10,30,50,40,20], valores por id")
    void recorridos() {
        insertarTodas(10, 20, 30, 40, 50);
        assertArrayEquals(new int[]{10, 30, 50, 40, 20}, avl.postorden());
        Suscripcion[] v = avl.valoresEnOrden();
        assertEquals(5, v.length);
        assertEquals(10, v[0].getId());
        assertEquals(50, v[4].getId());
        assertEquals(5, avl.dibujar().length);
    }

    @Test
    @DisplayName("AVL vacio || altura, recorridos, buscar y eliminar en arbol nuevo || 0, arreglos vacios, null y false")
    void vacio() {
        assertTrue(avl.estaVacio());
        assertEquals(0, avl.altura());
        assertEquals(0, avl.inorden().length);
        assertNull(avl.buscar(1));
        assertFalse(avl.eliminar(1));
        assertTrue(avl.estaBalanceado());
        assertThrows(IllegalArgumentException.class, () -> avl.factorEquilibrio(1));
    }
}
