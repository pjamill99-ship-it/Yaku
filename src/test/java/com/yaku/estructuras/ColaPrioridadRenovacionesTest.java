package com.yaku.estructuras;

import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Suscripcion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Cola de prioridad (min-heap) · ColaPrioridadRenovaciones")
class ColaPrioridadRenovacionesTest {

    private static Suscripcion s(int id, int clases) {
        return new Suscripcion(id, "EST00" + id, clases, LocalDate.of(2026, 1, 1),
                clases == 0 ? EstadoSuscripcion.AGOTADA : EstadoSuscripcion.ACTIVA);
    }

    @Test
    @DisplayName("Prioridad por menor saldo || encolar saldos 3, 0, 2, 1 || desencolar da 0, 1, 2, 3")
    void ordenDePrioridad() {
        ColaPrioridadRenovaciones c = new ColaPrioridadRenovaciones();
        c.encolar(s(1, 3));
        c.encolar(s(2, 0));
        c.encolar(s(3, 2));
        c.encolar(s(4, 1));
        assertEquals(0, c.frente().getClasesRestantes());
        assertEquals(0, c.desencolar().getClasesRestantes());
        assertEquals(1, c.desencolar().getClasesRestantes());
        assertEquals(2, c.desencolar().getClasesRestantes());
        assertEquals(3, c.desencolar().getClasesRestantes());
        assertTrue(c.estaVacia());
    }

    @Test
    @DisplayName("Empate de saldo y crecimiento del arreglo || 20 suscripciones en heap de capacidad 2 (saldos repetidos) || sale ordenado por saldo y luego por id")
    void empatesYCrecimiento() {
        ColaPrioridadRenovaciones c = new ColaPrioridadRenovaciones(2);
        for (int id = 20; id >= 1; id--) {
            c.encolar(s(id, id % 4));
        }
        assertEquals(20, c.tamanio());
        Suscripcion anterior = c.desencolar();
        while (!c.estaVacia()) {
            Suscripcion actual = c.desencolar();
            boolean ordenado = anterior.getClasesRestantes() < actual.getClasesRestantes()
                    || (anterior.getClasesRestantes() == actual.getClasesRestantes()
                        && anterior.getId() < actual.getId());
            assertTrue(ordenado, "orden incorrecto: " + anterior + " antes de " + actual);
            anterior = actual;
        }
    }

    @Test
    @DisplayName("Recorrer por prioridad sin vaciar || saldos 2, 1, 3 y recorrerPorPrioridad() || [1, 2, 3] y tamanio sigue en 3")
    void recorrerSinVaciar() {
        ColaPrioridadRenovaciones c = new ColaPrioridadRenovaciones();
        c.encolar(s(1, 2));
        c.encolar(s(2, 1));
        c.encolar(s(3, 3));
        Suscripcion[] orden = c.recorrerPorPrioridad();
        assertEquals(1, orden[0].getClasesRestantes());
        assertEquals(2, orden[1].getClasesRestantes());
        assertEquals(3, orden[2].getClasesRestantes());
        assertEquals(3, c.tamanio());
    }

    @Test
    @DisplayName("Empate de saldo: AGOTADA antes que ACTIVA || ACTIVA id 1 con 0 clases, AGOTADA id 9 con 0 clases, ACTIVA id 2 con 1 || sale primero la AGOTADA (id 9), luego id 1 y despues id 2")
    void empateAgotadaPrimero() {
        ColaPrioridadRenovaciones cola = new ColaPrioridadRenovaciones();
        cola.encolar(new Suscripcion(1, "EST001", 0, LocalDate.of(2026, 1, 1), EstadoSuscripcion.ACTIVA));
        cola.encolar(new Suscripcion(9, "EST009", 0, LocalDate.of(2026, 1, 1), EstadoSuscripcion.AGOTADA));
        cola.encolar(s(2, 1));
        assertEquals(9, cola.desencolar().getId());
        assertEquals(1, cola.desencolar().getId());
        assertEquals(2, cola.desencolar().getId());
    }

    @Test
    @DisplayName("Cola de prioridad vacia || desencolar() y frente() sobre cola nueva || IllegalStateException")
    void vacia() {
        ColaPrioridadRenovaciones c = new ColaPrioridadRenovaciones();
        assertTrue(c.estaVacia());
        assertThrows(IllegalStateException.class, c::desencolar);
        assertThrows(IllegalStateException.class, c::frente);
        assertEquals(0, c.recorrerPorPrioridad().length);
    }
}
