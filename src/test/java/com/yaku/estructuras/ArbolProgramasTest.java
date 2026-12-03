package com.yaku.estructuras;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.yaku.estructuras.ArbolProgramas.Lado.DERECHO;
import static com.yaku.estructuras.ArbolProgramas.Lado.IZQUIERDO;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Arbol binario · ArbolProgramas")
class ArbolProgramasTest {

    private ArbolProgramas a;

    @BeforeEach
    void preparar() {
        a = ArbolProgramas.crearProgramasYaku();
    }

    @Test
    @DisplayName("Construccion e insercion || arbol Yaku + insertar('Avanzado','Master',IZQUIERDO) || 11 → 12 nodos y altura 4")
    void insertar() {
        assertEquals(11, a.tamanio());
        assertEquals(4, a.altura());
        assertTrue(a.insertar("Avanzado", "Master", IZQUIERDO));
        assertEquals(12, a.tamanio());
        assertEquals("Master", a.buscar("Avanzado").getIzquierdo().getNombre());
    }

    @Test
    @DisplayName("Insercion invalida (binario) || 3er hijo en 'Formativo', padre inexistente, nombre repetido || false en los tres casos")
    void insertarInvalido() {
        assertFalse(a.insertar("Formativo", "Otro", IZQUIERDO));     // lado ocupado
        assertFalse(a.insertar("NoExiste", "Otro", DERECHO));        // padre no existe
        assertFalse(a.insertar("Básico", "Adultos", IZQUIERDO));     // nombre repetido
        assertEquals(11, a.tamanio());
    }

    @Test
    @DisplayName("Busqueda existente e inexistente || buscar('Intermedio') y buscar('Waterpolo') || nodo hoja 'Intermedio' y null")
    void buscar() {
        NodoPrograma n = a.buscar("intermedio");
        assertNotNull(n);
        assertTrue(n.esHoja());
        assertNull(a.buscar("Waterpolo"));
    }

    @Test
    @DisplayName("Recorridos preorden, inorden y postorden || arbol de programas Yaku || orden esperado de cada recorrido")
    void recorridos() {
        assertArrayEquals(new String[]{"Programa General", "Formativo", "Iniciación", "Básico",
                "Intermedio", "Perfeccionamiento", "Técnica", "Competencia", "Adultos",
                "Aprendizaje", "Avanzado"}, a.preorden());
        assertArrayEquals(new String[]{"Básico", "Iniciación", "Intermedio", "Formativo",
                "Técnica", "Perfeccionamiento", "Competencia", "Programa General",
                "Aprendizaje", "Adultos", "Avanzado"}, a.inorden());
        assertArrayEquals(new String[]{"Básico", "Intermedio", "Iniciación", "Técnica",
                "Competencia", "Perfeccionamiento", "Formativo", "Aprendizaje", "Avanzado",
                "Adultos", "Programa General"}, a.postorden());
    }

    @Test
    @DisplayName("Eliminar subarbol || eliminar('Formativo') y eliminar('Nada') || quita 7 nodos (quedan 4, altura 3) y 0")
    void eliminar() {
        assertEquals(7, a.eliminar("Formativo"));
        assertEquals(4, a.tamanio());
        assertEquals(3, a.altura());
        assertNull(a.buscar("Básico"));
        assertEquals(0, a.eliminar("Nada"));
    }

    @Test
    @DisplayName("Arbol vacio || recorridos y altura de un arbol nuevo; luego insertar raiz || arreglos vacios, altura 0; raiz creada")
    void vacio() {
        ArbolProgramas v = new ArbolProgramas();
        assertTrue(v.estaVacio());
        assertEquals(0, v.altura());
        assertEquals(0, v.preorden().length);
        assertEquals(0, v.dibujar().length);
        assertNull(v.buscar("x"));
        assertTrue(v.insertar(null, "Raiz", IZQUIERDO));
        assertEquals(1, v.altura());
    }

    @Test
    @DisplayName("Posiciones para dibujar || dibujar() del arbol Yaku || 11 posiciones, raiz en nivel 0 con columna = indice inorden 7")
    void dibujar() {
        PosicionNodo[] p = a.dibujar();
        assertEquals(11, p.length);
        assertEquals("Programa General", p[0].etiqueta());
        assertEquals(0, p[0].nivel());
        assertEquals(-1, p[0].padre());
        assertEquals(7, p[0].columna());
    }
}
