package com.yaku.estructuras;

import com.yaku.model.EstadoSuscripcion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.yaku.model.EstadoSuscripcion.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Grafo dirigido · GrafoDirigido")
class GrafoDirigidoTest {

    private GrafoDirigido<String> g;

    @BeforeEach
    void preparar() {
        g = new GrafoDirigido<>(String[]::new);
        g.agregarArista("A", "B");
        g.agregarArista("A", "C");
        g.agregarArista("B", "D");
        g.agregarArista("C", "D");
        g.agregarVertice("E");          // aislado
    }

    @Test
    @DisplayName("Insertar vertices y aristas || aristas A→B, A→C, B→D, C→D (+A→B repetida) y vertice E || 5 vertices y 4 aristas (sin duplicar)")
    void insertar() {
        g.agregarArista("A", "B");      // repetida: no se duplica
        assertEquals(5, g.cantidadVertices());
        assertEquals(4, g.cantidadAristas());
        assertArrayEquals(new String[]{"A", "B", "C", "D", "E"}, g.vertices());
    }

    @Test
    @DisplayName("Buscar arista existente e inexistente || existeArista(A,B), (B,A), (X,A) || true, false, false")
    void buscarArista() {
        assertTrue(g.existeArista("A", "B"));
        assertFalse(g.existeArista("B", "A"));
        assertFalse(g.existeArista("X", "A"));
        assertArrayEquals(new String[]{"B", "C"}, g.adyacentes("A"));
        assertEquals(0, g.adyacentes("X").length);
    }

    @Test
    @DisplayName("Recorrido BFS con cola propia || alcanzablesDesde('A') y desde 'E' || [B, C, D] y []")
    void bfs() {
        assertArrayEquals(new String[]{"B", "C", "D"}, g.alcanzablesDesde("A"));
        assertEquals(0, g.alcanzablesDesde("E").length);
        assertEquals(0, g.alcanzablesDesde("Z").length);
    }

    @Test
    @DisplayName("Maquina de estados de suscripcion || grafo ACTIVA/AGOTADA/CANCELADA y BFS desde CANCELADA || CANCELADA→ACTIVA permitido, CANCELADA→AGOTADA no; alcanza [ACTIVA, AGOTADA]")
    void maquinaEstados() {
        GrafoDirigido<EstadoSuscripcion> m = new GrafoDirigido<>(EstadoSuscripcion[]::new);
        m.agregarArista(ACTIVA, AGOTADA);
        m.agregarArista(ACTIVA, CANCELADA);
        m.agregarArista(AGOTADA, ACTIVA);
        m.agregarArista(AGOTADA, CANCELADA);
        m.agregarArista(CANCELADA, ACTIVA);
        assertTrue(m.existeArista(CANCELADA, ACTIVA));
        assertFalse(m.existeArista(CANCELADA, AGOTADA));
        assertArrayEquals(new EstadoSuscripcion[]{ACTIVA, AGOTADA}, m.alcanzablesDesde(CANCELADA));
    }
}
