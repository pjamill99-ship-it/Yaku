package com.yaku.estructuras;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Arbol binario de busqueda · ArbolBinarioBusqueda")
class ArbolBinarioBusquedaTest {

    private ArbolBinarioBusqueda<String> abb;

    @BeforeEach
    void preparar() {
        abb = new ArbolBinarioBusqueda<>(s -> s, String[]::new);
        for (String s : new String[]{"mendoza", "castro", "torres", "abad", "flores", "ramos", "vargas"}) {
            abb.insertar(s);
        }
    }

    @Test
    @DisplayName("Insercion y recorrido inorden || insertar mendoza, castro, torres, abad, flores, ramos, vargas || inorden alfabetico y tamanio 7")
    void inorden() {
        assertEquals(7, abb.tamano());
        assertArrayEquals(new String[]{"abad", "castro", "flores", "mendoza", "ramos", "torres", "vargas"},
                abb.enOrden());
    }

    @Test
    @DisplayName("Recorridos preorden y postorden || mismo arbol || pre [mendoza, castro, abad, flores, torres, ramos, vargas] y post [abad, flores, castro, ramos, vargas, torres, mendoza]")
    void preYPostorden() {
        assertArrayEquals(new String[]{"mendoza", "castro", "abad", "flores", "torres", "ramos", "vargas"},
                abb.preorden());
        assertArrayEquals(new String[]{"abad", "flores", "castro", "ramos", "vargas", "torres", "mendoza"},
                abb.postorden());
    }

    @Test
    @DisplayName("Busqueda existente e inexistente || buscar('flores'), buscar('zapata'), prefijo 'ca' / 'x' || 'flores', null, [castro], []")
    void buscar() {
        assertEquals("flores", abb.buscar("flores"));
        assertNull(abb.buscar("zapata"));
        assertArrayEquals(new String[]{"castro"}, abb.buscarPorPrefijo("ca"));
        assertEquals(0, abb.buscarPorPrefijo("x").length);
    }

    @Test
    @DisplayName("Eliminar nodo con dos hijos || eliminar('castro') y eliminar('zapata') || true (inorden sigue ordenado sin castro) y false")
    void eliminar() {
        assertTrue(abb.eliminar("castro"));
        assertFalse(abb.eliminar("zapata"));
        assertArrayEquals(new String[]{"abad", "flores", "mendoza", "ramos", "torres", "vargas"}, abb.enOrden());
        assertEquals(6, abb.tamano());
    }

    @Test
    @DisplayName("Altura y posiciones de dibujo || arbol balanceado de 7 nodos || altura 3 y raiz 'mendoza' en columna 3, nivel 0")
    void alturaYDibujo() {
        assertEquals(3, abb.altura());
        PosicionNodo[] p = abb.dibujar(s -> s);
        assertEquals(7, p.length);
        assertEquals("mendoza", p[0].etiqueta());
        assertEquals(3, p[0].columna());
        assertEquals(0, p[0].nivel());
    }

    @Test
    @DisplayName("ABB vacio || recorridos, altura y buscar en arbol nuevo || arreglos vacios, altura 0 y null")
    void vacio() {
        ArbolBinarioBusqueda<String> v = new ArbolBinarioBusqueda<>(s -> s, String[]::new);
        assertTrue(v.estaVacio());
        assertEquals(0, v.altura());
        assertEquals(0, v.enOrden().length);
        assertEquals(0, v.preorden().length);
        assertNull(v.buscar("a"));
        assertFalse(v.eliminar("a"));
    }
}
