package com.yaku.estructuras;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Pila · PilaAcciones")
class PilaAccionesTest {

    private PilaAcciones<String> pila;

    @BeforeEach
    void preparar() {
        pila = new PilaAcciones<>();
    }

    @Test
    @DisplayName("Push y peek || push('Registro EST001'), push('Edicion EST002') || peek = 'Edicion EST002' y tamanio 2")
    void pushPeek() {
        pila.push("Registro EST001");
        pila.push("Edicion EST002");
        assertEquals("Edicion EST002", pila.peek());
        assertEquals(2, pila.tamanio());
    }

    @Test
    @DisplayName("Orden LIFO con pop || push A, B, C y pop x3 || C, B, A y la pila queda vacia")
    void popLifo() {
        pila.push("A");
        pila.push("B");
        pila.push("C");
        assertEquals("C", pila.pop());
        assertEquals("B", pila.pop());
        assertEquals("A", pila.pop());
        assertTrue(pila.estaVacia());
    }

    @Test
    @DisplayName("Pila vacia || pop() y peek() sobre pila nueva || IllegalStateException en ambos")
    void pilaVacia() {
        assertTrue(pila.estaVacia());
        assertThrows(IllegalStateException.class, () -> pila.pop());
        assertThrows(IllegalStateException.class, () -> pila.peek());
    }

    @Test
    @DisplayName("Visualizar y recorrer sin modificar || push A, B y visualizar() || 'CIMA → [B] → [A] → FONDO', arreglo [B, A] y tamanio 2")
    void visualizar() {
        pila.push("A");
        pila.push("B");
        assertEquals("CIMA → [B] → [A] → FONDO", pila.visualizar());
        assertArrayEquals(new String[]{"B", "A"}, pila.aLista(String[]::new));
        assertEquals(2, pila.tamanio());
        assertEquals("CIMA → (pila vacía) ← FONDO", new PilaAcciones<String>().visualizar());
    }
}
