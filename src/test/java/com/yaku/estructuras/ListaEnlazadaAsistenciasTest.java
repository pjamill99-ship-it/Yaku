package com.yaku.estructuras;

import com.yaku.model.RegistroAsistencia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Lista enlazada simple · ListaEnlazadaAsistencias (TAD_GestionAsistencia)")
class ListaEnlazadaAsistenciasTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 3);
    private TAD_GestionAsistencia tad;
    private ListaEnlazadaAsistencias lista;

    private static RegistroAsistencia r(int id, String est, String hora) {
        return new RegistroAsistencia(id, est, HOY, LocalTime.parse(hora));
    }

    @BeforeEach
    void preparar() {
        lista = new ListaEnlazadaAsistencias();
        tad = lista;   // se usa a traves del TAD
        tad.insertar(r(3, "EST001", "10:30"));
        tad.insertar(r(1, "EST002", "09:00"));
        tad.insertar(r(2, "EST001", "08:15"));
    }

    private static int[] ids(RegistroAsistencia[] arr) {
        int[] r = new int[arr.length];
        for (int i = 0; i < arr.length; i++) {
            r[i] = arr[i].getId();
        }
        return r;
    }

    @Test
    @DisplayName("Insercion al final || insertar ids 3, 1, 2 || recorrer() = [3, 1, 2] y tamanio 3")
    void insertarAlFinal() {
        assertArrayEquals(new int[]{3, 1, 2}, ids(tad.recorrer()));
        assertEquals(3, tad.obtenerTamanio());
        assertFalse(tad.estaVacia());
    }

    @Test
    @DisplayName("Eliminar por id (cabeza, medio, cola) || eliminarPorId(3), (2) y luego insertar 9 || [1] y luego [1, 9]")
    void eliminarPorId() {
        assertTrue(tad.eliminarPorId(3));   // cabeza
        assertTrue(tad.eliminarPorId(2));   // cola
        assertArrayEquals(new int[]{1}, ids(tad.recorrer()));
        tad.insertar(r(9, "EST003", "11:00"));   // la cola debe seguir siendo valida
        assertArrayEquals(new int[]{1, 9}, ids(tad.recorrer()));
    }

    @Test
    @DisplayName("Eliminar id inexistente || eliminarPorId(99) || false y la lista no cambia")
    void eliminarInexistente() {
        assertFalse(tad.eliminarPorId(99));
        assertEquals(3, tad.obtenerTamanio());
    }

    @Test
    @DisplayName("Busqueda secuencial existente || buscarPorEstudiante('EST001') y buscarPorId(1) || ids [3, 2] y el registro de EST002")
    void buscarExistente() {
        assertArrayEquals(new int[]{3, 2}, ids(tad.buscarPorEstudiante("EST001")));
        assertEquals("EST002", lista.buscarPorId(1).getEstudianteId());
    }

    @Test
    @DisplayName("Busqueda secuencial inexistente || buscarPorEstudiante('EST999') y buscarPorId(77) || arreglo vacio y null")
    void buscarInexistente() {
        assertEquals(0, tad.buscarPorEstudiante("EST999").length);
        assertNull(lista.buscarPorId(77));
    }

    @Test
    @DisplayName("Ordenar por id (insercion sobre nodos) || ids [3, 1, 2] || [1, 2, 3]")
    void ordenarPorId() {
        tad.ordenarPorId();
        assertArrayEquals(new int[]{1, 2, 3}, ids(tad.recorrer()));
        tad.insertar(r(4, "EST004", "07:00"));   // la cola se recalculo bien
        assertArrayEquals(new int[]{1, 2, 3, 4}, ids(tad.recorrer()));
    }

    @Test
    @DisplayName("Ordenar por hora || horas 10:30, 09:00, 08:15 || ids [2, 1, 3] (08:15, 09:00, 10:30)")
    void ordenarPorHora() {
        lista.ordenarPorHora();
        assertArrayEquals(new int[]{2, 1, 3}, ids(lista.recorrer()));
    }

    @Test
    @DisplayName("Lista vacia || recorrer, ordenar y eliminar en lista nueva || arreglo vacio, sin errores y false")
    void vacia() {
        ListaEnlazadaAsistencias vacia = new ListaEnlazadaAsistencias();
        assertTrue(vacia.estaVacia());
        vacia.ordenarPorId();
        assertEquals(0, vacia.recorrer().length);
        assertFalse(vacia.eliminarPorId(1));
    }

    @Test
    @DisplayName("Ordenar por alumno || [#3 EST001 10:30, #1 EST002 09:00, #2 EST001 08:15]; EST001 = 'Quispe', EST002 = 'Castro' || [#1 (Castro), #2 (Quispe 08:15), #3 (Quispe 10:30)]; la clave se calcula una vez por nodo")
    void ordenarPorAlumno() {
        int[] consultas = new int[1];
        lista.ordenarPorAlumno(codigo -> {
            consultas[0]++;
            return codigo.equals("EST001") ? "quispe mateo" : "castro luciana";
        });
        assertArrayEquals(new int[]{1, 2, 3}, ids(lista.recorrer()));
        assertEquals(3, consultas[0]);
        lista.insertar(r(4, "EST002", "07:00"));
        lista.ordenarPorAlumno(codigo -> codigo.equals("EST001") ? "quispe mateo" : "castro luciana");
        assertArrayEquals(new int[]{4, 1, 2, 3}, ids(lista.recorrer()));
    }
}
