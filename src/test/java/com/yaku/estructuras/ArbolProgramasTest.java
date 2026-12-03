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

    private static String[] nombres(NodoPrograma[] nodos) {
        String[] r = new String[nodos.length];
        for (int i = 0; i < nodos.length; i++) {
            r[i] = nodos[i].getNombre();
        }
        return r;
    }

    @Test
    @DisplayName("Construccion e insercion || arbol Yaku + insertar(Avanzado(9), 10, 'Master', IZQUIERDO) || 9 → 10 nodos; altura 4; Master es hijo izquierdo de Avanzado")
    void insertar() {
        assertEquals(9, a.tamanio());
        assertEquals(4, a.altura());
        assertTrue(a.insertar(9, 10, "Master", IZQUIERDO));
        assertEquals(10, a.tamanio());
        assertEquals("Master", a.buscar("Avanzado").getIzquierdo().getNombre());
    }

    @Test
    @DisplayName("Insercion invalida || lado ocupado, padre inexistente, nombre e id repetidos || false en los cuatro casos y tamanio 9")
    void insercionInvalida() {
        assertFalse(a.insertar(1, 20, "Otro", IZQUIERDO));          // Formativo ocupa ese lado
        assertFalse(a.ladoLibre(1, DERECHO));
        assertFalse(a.insertar(99, 21, "Otro", DERECHO));            // padre inexistente
        assertFalse(a.insertar(5, 22, "básico", IZQUIERDO));         // nombre repetido (sin mayusculas)
        assertFalse(a.insertar(5, 6, "Nuevo", IZQUIERDO));            // id repetido
        assertTrue(a.ladoLibre(5, IZQUIERDO));
        assertEquals(9, a.tamanio());
    }

    @Test
    @DisplayName("Busqueda existente e inexistente || buscar('intermedio'), buscarPorId(8), buscar('Natación Libre') || nodo Intermedio, nodo Aprendizaje, null")
    void buscar() {
        assertEquals(7, a.buscar("intermedio").getId());
        assertEquals("Aprendizaje", a.buscarPorId(8).getNombre());
        assertNull(a.buscar("Natación Libre"));
        assertNull(a.buscarPorId(42));
    }

    @Test
    @DisplayName("Recorridos || preorden, inorden y postorden del arbol Yaku || pre [General, Formativo, Iniciación, Básico, Intermedio, Perfecc., Adultos, Aprendizaje, Avanzado]; in [Básico, Iniciación, Intermedio, Formativo, ...]; post termina en General")
    void recorridos() {
        assertArrayEquals(new String[]{"Programa General", "Formativo", "Iniciación", "Básico", "Intermedio",
                "Perfeccionamiento", "Adultos", "Aprendizaje", "Avanzado"}, nombres(a.preorden()));
        assertArrayEquals(new String[]{"Básico", "Iniciación", "Intermedio", "Formativo", "Perfeccionamiento",
                "Programa General", "Aprendizaje", "Adultos", "Avanzado"}, nombres(a.inorden()));
        assertArrayEquals(new String[]{"Básico", "Intermedio", "Iniciación", "Perfeccionamiento", "Formativo",
                "Aprendizaje", "Avanzado", "Adultos", "Programa General"}, nombres(a.postorden()));
    }

    @Test
    @DisplayName("Subarbol para filtrar alumnos || idsDelSubarbol(Formativo=2) e idsDelSubarbol(99) || [2, 4, 6, 7, 5] (busqueda + preorden) y arreglo vacio")
    void subarbol() {
        assertArrayEquals(new int[]{2, 4, 6, 7, 5}, a.idsDelSubarbol(2));
        assertArrayEquals(new int[]{8}, a.idsDelSubarbol(8));
        assertEquals(0, a.idsDelSubarbol(99).length);
    }

    @Test
    @DisplayName("Reporte (preorden) y conteo por programa (postorden) || alumnos: Básico 3, Intermedio 1, Perfecc. 2, Aprendizaje 4 || reporte indentado de 9 lineas; Iniciación 4, Formativo 6, Adultos 4, General 10")
    void reporteYConteo() {
        String[] reporte = a.reporteEstructura();
        assertEquals(9, reporte.length);
        assertEquals("Programa General", reporte[0]);
        assertEquals("            └─ Básico  (izq.)", reporte[3]);   // profundidad 3: 12 espacios
        ArbolProgramas.ConteoPrograma[] filas = a.conteoPorPrograma(n -> switch (n.getNombre()) {
            case "Básico" -> 3;
            case "Intermedio" -> 1;
            case "Perfeccionamiento" -> 2;
            case "Aprendizaje" -> 4;
            default -> 0;
        });
        assertEquals("Programa General", filas[8].nodo().getNombre());   // postorden: la raiz al final
        assertEquals(10, filas[8].total());
        assertEquals(4, filas[2].total());                                 // Iniciación
        assertEquals(6, filas[4].total());                                 // Formativo
        assertEquals(4, filas[7].total());                                 // Adultos
        assertEquals(0, filas[4].directos());
    }

    @Test
    @DisplayName("Eliminar nivel hoja || eliminarHoja(Básico=6), (Iniciación=4, no hoja), (raiz=1), (99) || true, false, false, false; 8 nodos; Iniciación ya no tiene hijo izquierdo")
    void eliminarHoja() {
        assertTrue(a.eliminarHoja(6));
        assertFalse(a.eliminarHoja(4));
        assertFalse(a.eliminarHoja(1));
        assertFalse(a.eliminarHoja(99));
        assertEquals(8, a.tamanio());
        assertNull(a.buscar("Iniciación").getIzquierdo());
        assertEquals(4, a.altura());
        assertTrue(a.eliminarHoja(7));
        assertEquals(3, a.altura());
    }

    @Test
    @DisplayName("Arbol vacio || arbol nuevo: altura, recorridos, buscar, eliminarHoja; luego insertarRaiz dos veces || 0, arreglos vacios, null, false; true y false")
    void vacio() {
        ArbolProgramas v = new ArbolProgramas();
        assertTrue(v.estaVacio());
        assertEquals(0, v.altura());
        assertEquals(0, v.preorden().length);
        assertEquals(0, v.reporteEstructura().length);
        assertNull(v.buscar("X"));
        assertFalse(v.eliminarHoja(1));
        assertFalse(v.insertar(1, 2, "X", IZQUIERDO));
        assertTrue(v.insertarRaiz(1, "Raíz"));
        assertFalse(v.insertarRaiz(2, "Otra"));
    }
}
