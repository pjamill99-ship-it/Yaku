package com.yaku.estructuras;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Cola FIFO · ColaRecepcion")
class ColaRecepcionTest {

    private ColaRecepcion<String> cola;

    @BeforeEach
    void preparar() {
        cola = new ColaRecepcion<>();
    }

    @Test
    @DisplayName("Enqueue y frente || enqueue EST001, EST002, EST003 || frente = EST001 y tamanio 3")
    void enqueue() {
        cola.enqueue("EST001");
        cola.enqueue("EST002");
        cola.enqueue("EST003");
        assertEquals("EST001", cola.frente());
        assertEquals(3, cola.tamanio());
    }

    @Test
    @DisplayName("Orden FIFO con dequeue || enqueue A, B, C y dequeue x3 || A, B, C y la cola queda vacia")
    void fifo() {
        cola.enqueue("A");
        cola.enqueue("B");
        cola.enqueue("C");
        assertEquals("A", cola.dequeue());
        assertEquals("B", cola.dequeue());
        assertEquals("C", cola.dequeue());
        assertTrue(cola.estaVacia());
        cola.enqueue("D");                       // tras vaciarse, fin debe reiniciarse bien
        assertEquals("D", cola.frente());
        assertEquals(1, cola.tamanio());
    }

    @Test
    @DisplayName("Cola vacia || dequeue() y frente() sobre cola nueva || IllegalStateException en ambos")
    void colaVacia() {
        assertTrue(cola.estaVacia());
        assertThrows(IllegalStateException.class, () -> cola.dequeue());
        assertThrows(IllegalStateException.class, () -> cola.frente());
    }

    @Test
    @DisplayName("Recorrer y buscar sin modificar || cola [A, B] y contiene('B') / contiene('Z') || arreglo [A, B], true, false y tamanio 2")
    void recorrerYBuscar() {
        cola.enqueue("A");
        cola.enqueue("B");
        assertArrayEquals(new String[]{"A", "B"}, cola.recorrer(String[]::new));
        assertTrue(cola.contiene("B"::equals));
        assertFalse(cola.contiene("Z"::equals));
        assertEquals(2, cola.tamanio());
    }
}
