package com.yaku.estructuras;

import com.yaku.model.Paquete;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas del arreglo {@link CatalogoPaquetes}.
 * Formato de @DisplayName: "Funcionalidad || Entrada || Resultado esperado"
 * (se usa para generar la tabla del Capitulo 13 del informe).
 */
@DisplayName("Arreglo · CatalogoPaquetes")
class CatalogoPaquetesTest {

    private CatalogoPaquetes catalogo;

    @BeforeEach
    void preparar() {
        catalogo = new CatalogoPaquetes(4);
        catalogo.insertar(new Paquete("Estandar 12", 12, 120.0));
        catalogo.insertar(new Paquete("Estandar 24", 24, 200.0));
    }

    @Test
    @DisplayName("Insertar paquete || Insertar 'Intensivo 36' en catalogo con 2 paquetes || tamanio 3 y queda en la posicion 2")
    void insertar() {
        assertTrue(catalogo.insertar(new Paquete("Intensivo 36", 36, 270.0)));
        assertEquals(3, catalogo.tamanio());
        assertEquals("Intensivo 36", catalogo.obtener(2).nombre());
    }

    @Test
    @DisplayName("Insertar en arreglo lleno || Insertar 3 paquetes en catalogo de capacidad 4 con 2 || los 2 primeros entran, el tercero devuelve false")
    void insertarLleno() {
        assertTrue(catalogo.insertar(new Paquete("A", 1, 10)));
        assertTrue(catalogo.insertar(new Paquete("B", 2, 20)));
        assertTrue(catalogo.estaLleno());
        assertFalse(catalogo.insertar(new Paquete("C", 3, 30)));
        assertEquals(4, catalogo.tamanio());
    }

    @Test
    @DisplayName("Actualizar paquete || actualizar(0, 'Estandar 12' a S/ 110) || la posicion 0 cambia de precio y devuelve el anterior")
    void actualizar() {
        Paquete anterior = catalogo.actualizar(0, new Paquete("Estandar 12", 12, 110.0));
        assertEquals(120.0, anterior.precio());
        assertEquals(110.0, catalogo.obtener(0).precio());
    }

    @Test
    @DisplayName("Eliminar con desplazamiento || eliminar(0) en [E12, E24, I36] || queda [E24, I36] sin huecos")
    void eliminarDesplaza() {
        catalogo.insertar(new Paquete("Intensivo 36", 36, 270.0));
        Paquete eliminado = catalogo.eliminar(0);
        assertEquals("Estandar 12", eliminado.nombre());
        assertEquals(2, catalogo.tamanio());
        assertEquals("Estandar 24", catalogo.obtener(0).nombre());
        assertEquals("Intensivo 36", catalogo.obtener(1).nombre());
    }

    @Test
    @DisplayName("Eliminar indice invalido || eliminar(5) en catalogo de 2 || IndexOutOfBoundsException")
    void eliminarFueraDeRango() {
        assertThrows(IndexOutOfBoundsException.class, () -> catalogo.eliminar(5));
        assertThrows(IndexOutOfBoundsException.class, () -> catalogo.eliminar(-1));
    }

    @Test
    @DisplayName("Busqueda secuencial existente || buscarPorClases(24) y buscarPorNombre('estandar 12') || indices 1 y 0")
    void buscarExistente() {
        assertEquals(1, catalogo.buscarPorClases(24));
        assertEquals(0, catalogo.buscarPorNombre("estandar 12"));
    }

    @Test
    @DisplayName("Busqueda secuencial inexistente || buscarPorClases(99) y buscarPorNombre('Verano') || -1 en ambos casos")
    void buscarInexistente() {
        assertEquals(-1, catalogo.buscarPorClases(99));
        assertEquals(-1, catalogo.buscarPorNombre("Verano"));
    }

    @Test
    @DisplayName("Recorrer arreglo || recorrer() en catalogo de 2 || arreglo de tamanio exacto 2 en orden de insercion")
    void recorrer() {
        Paquete[] todos = catalogo.recorrer();
        assertEquals(2, todos.length);
        assertEquals("Estandar 12", todos[0].nombre());
        assertEquals("Estandar 24", todos[1].nombre());
    }

    @Test
    @DisplayName("Copia manual independiente || copiar() y luego eliminar(0) en la copia || el original conserva sus 2 paquetes")
    void copiar() {
        CatalogoPaquetes copia = catalogo.copiar();
        copia.eliminar(0);
        assertEquals(1, copia.tamanio());
        assertEquals(2, catalogo.tamanio());
        assertEquals(catalogo.capacidad(), copia.capacidad());
    }

    @Test
    @DisplayName("Comparar y ordenar por precio por clase || [E12 S/10, E24 S/8.33, X S/15] || E24 < E12 y el orden queda [E24, E12, X]")
    void compararYOrdenar() {
        catalogo.insertar(new Paquete("X", 2, 30.0));
        assertTrue(catalogo.compararPorPrecioPorClase(1, 0) < 0);
        catalogo.ordenarPorPrecioPorClase();
        assertEquals("Estandar 24", catalogo.obtener(0).nombre());
        assertEquals("Estandar 12", catalogo.obtener(1).nombre());
        assertEquals("X", catalogo.obtener(2).nombre());
        assertEquals(0, catalogo.indiceMejorPrecio());
    }

    @Test
    @DisplayName("Fusion de catalogos || [E12, E24] fusionar [E24, Verano 16] || [E12, E24, Verano 16] sin duplicados y originales intactos")
    void fusionar() {
        CatalogoPaquetes promo = new CatalogoPaquetes(3);
        promo.insertar(new Paquete("Estandar 24", 24, 200.0));
        promo.insertar(new Paquete("Verano 16", 16, 144.0));

        CatalogoPaquetes fusion = catalogo.fusionar(promo);
        assertEquals(3, fusion.tamanio());
        assertEquals(7, fusion.capacidad());
        assertEquals(2, fusion.buscarPorNombre("Verano 16"));
        assertEquals(2, catalogo.tamanio());
        assertEquals(2, promo.tamanio());
    }

    @Test
    @DisplayName("Catalogo vacio || recorrer() e indiceMejorPrecio() en catalogo nuevo || arreglo vacio y -1")
    void vacio() {
        CatalogoPaquetes vacio = new CatalogoPaquetes();
        assertTrue(vacio.estaVacio());
        assertEquals(0, vacio.recorrer().length);
        assertEquals(-1, vacio.indiceMejorPrecio());
        assertEquals(10, vacio.capacidad());
    }
}
