package com.yaku.estructuras;

import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Suscripcion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Arbol AVL (indice de saldos por codigo) · ArbolAVLSuscripciones")
class ArbolAVLSuscripcionesTest {

    private ArbolAVLSuscripciones avl;

    @BeforeEach
    void preparar() {
        avl = new ArbolAVLSuscripciones();
    }

    /** Codigo de alumno con ancho fijo, como los que genera Yaku: 10 -> "EST010". */
    private static String k(int n) {
        return String.format("EST%03d", n);
    }

    private static String[] ks(int... ns) {
        String[] r = new String[ns.length];
        for (int i = 0; i < ns.length; i++) {
            r[i] = k(ns[i]);
        }
        return r;
    }

    private void insertarTodas(int... claves) {
        for (int c : claves) {
            avl.insertar(k(c), new Suscripcion(c, k(c), c, LocalDate.of(2026, 1, 1), EstadoSuscripcion.ACTIVA));
        }
    }

    /** |FE| <= 1 en cada nodo, alturas correctas e inorden estrictamente creciente. */
    private void verificarInvariante() {
        assertTrue(avl.estaBalanceado(), "algun nodo tiene |FE| > 1");
        String[] in = avl.inorden();
        for (int i = 1; i < in.length; i++) {
            assertTrue(in[i - 1].compareTo(in[i]) < 0, "inorden no ordenado");
        }
        for (String c : in) {
            assertTrue(Math.abs(avl.factorEquilibrio(c)) <= 1, "FE fuera de rango en " + c);
        }
    }

    @Test
    @DisplayName("Inserciones ascendentes (caso RR) || insertar EST010..EST050 en orden ascendente (codigos correlativos) || rotaciones simples izquierda en EST010 y EST030; |FE|<=1; inorden ordenado; raiz EST020")
    void ascendentes() {
        insertarTodas(10, 20, 30, 40, 50);
        verificarInvariante();
        assertArrayEquals(ks(10, 20, 30, 40, 50), avl.inorden());
        assertArrayEquals(ks(20, 10, 40, 30, 50), avl.preorden());
        assertArrayEquals(new String[]{"Rotación simple izquierda en nodo EST010",
                "Rotación simple izquierda en nodo EST030"}, avl.logRotaciones());
        assertEquals(3, avl.altura());
    }

    @Test
    @DisplayName("Inserciones descendentes (caso LL) || insertar 50,40,30 || 'Rotación simple derecha en nodo EST050'; raiz 40; |FE|<=1")
    void descendentes() {
        insertarTodas(50, 40, 30);
        verificarInvariante();
        assertArrayEquals(ks(40, 30, 50), avl.preorden());
        assertArrayEquals(new String[]{"Rotación simple derecha en nodo EST050"}, avl.logRotaciones());
    }

    @Test
    @DisplayName("Rotacion doble izquierda-derecha (caso LR) || insertar EST030, EST010, EST020 || una rotacion doble LR en EST030; raiz EST020; |FE|<=1")
    void casoLR() {
        insertarTodas(30, 10, 20);
        verificarInvariante();
        assertArrayEquals(ks(20, 10, 30), avl.preorden());
        assertEquals(1, avl.logRotaciones().length);
        assertTrue(avl.logRotaciones()[0].startsWith("Rotación doble izquierda-derecha en nodo EST030"));
    }

    @Test
    @DisplayName("Rotacion doble derecha-izquierda (caso RL) || insertar EST010, EST030, EST020 || una rotacion doble RL en EST010; raiz EST020; |FE|<=1")
    void casoRL() {
        insertarTodas(10, 30, 20);
        verificarInvariante();
        assertArrayEquals(ks(20, 10, 30), avl.preorden());
        assertTrue(avl.logRotaciones()[0].startsWith("Rotación doble derecha-izquierda en nodo EST010"));
    }

    @Test
    @DisplayName("Secuencia grande ordenada || insertar EST0001..EST1000 en orden ascendente || |FE|<=1 en todo nodo y altura <= 1.44·log2(1001) (≈14)")
    void secuenciaGrande() {
        for (int i = 1; i <= 1000; i++) {
            avl.insertar(String.format("EST%04d", i), null);
        }
        verificarInvariante();
        assertEquals(1000, avl.tamanio());
        assertTrue(avl.altura() <= 14, "altura " + avl.altura());
    }

    @Test
    @DisplayName("Eliminacion con rebalanceo || arbol 20,10,30,40 y eliminar(10) || 'Rotación simple izquierda en nodo EST020'; inorden [20,30,40]; |FE|<=1")
    void eliminarConRebalanceo() {
        insertarTodas(20, 10, 30, 40);
        avl.limpiarLog();
        assertTrue(avl.eliminar(k(10)));
        verificarInvariante();
        assertArrayEquals(ks(20, 30, 40), avl.inorden());
        assertArrayEquals(new String[]{"Rotación simple izquierda en nodo EST020"}, avl.logRotaciones());
        assertEquals(3, avl.tamanio());
    }

    @Test
    @DisplayName("Eliminacion de nodo con dos hijos e inexistente || EST0001..EST0015 y eliminar EST0008 (raiz), EST0004, EST0012 y EST0099 || true x3, false; |FE|<=1 tras cada paso")
    void eliminarVarios() {
        for (int i = 1; i <= 15; i++) {
            avl.insertar(String.format("EST%04d", i), null);
        }
        assertTrue(avl.eliminar("EST0008"));
        verificarInvariante();
        assertTrue(avl.eliminar("EST0004"));
        verificarInvariante();
        assertTrue(avl.eliminar("EST0012"));
        verificarInvariante();
        assertFalse(avl.eliminar("EST0099"));
        assertEquals(12, avl.tamanio());
        assertNull(avl.buscar("EST0008"));
    }

    @Test
    @DisplayName("Busqueda existente e inexistente || buscar(EST030) y buscar(EST035) en EST010..EST050 || suscripcion de EST030 y null")
    void buscar() {
        insertarTodas(10, 20, 30, 40, 50);
        assertEquals(k(30), avl.buscar(k(30)).getEstudianteId());
        assertNull(avl.buscar(k(35)));
        assertFalse(avl.contiene(k(35)));
    }

    @Test
    @DisplayName("Recorridos inorden, preorden, postorden y valores || EST010..EST050 || post [EST010, EST030, EST050, EST040, EST020], valores ordenados por codigo")
    void recorridos() {
        insertarTodas(10, 20, 30, 40, 50);
        assertArrayEquals(ks(10, 30, 50, 40, 20), avl.postorden());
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
        assertNull(avl.buscar(k(1)));
        assertFalse(avl.eliminar(k(1)));
        assertTrue(avl.estaBalanceado());
        assertThrows(IllegalArgumentException.class, () -> avl.factorEquilibrio(k(1)));
    }
}
