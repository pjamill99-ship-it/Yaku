package com.yaku.estructuras;

import com.yaku.model.RegistroAsistencia;

/**
 * LISTA ENLAZADA SIMPLE de registros de asistencia; implementa el TAD
 * {@link TAD_GestionAsistencia}.
 *
 * <p>Cada {@link Nodo} guarda un dato y la referencia al {@code siguiente}; la
 * lista conoce su primer nodo ({@code cabeza}) y, para insertar al final en
 * O(1), tambien el ultimo ({@code cola}). Solo se puede avanzar hacia adelante
 * (no hay enlace al anterior).</p>
 *
 * <pre>
 *  cabeza                                   cola
 *   [#1|•]──▶[#2|•]──▶[#3|•]──▶ ... ──▶[#n|null]
 * </pre>
 *
 * <p>Complejidad: insertar al final O(1); eliminar por id, buscar y recorrer
 * O(n); ordenar (insercion sobre nodos) O(n²).</p>
 *
 * <p>En Yaku contiene las asistencias del dia: el servicio la carga desde la
 * base de datos y la ordena por hora con {@link #ordenarPorHora()}; las
 * pantallas Inicio y Asistencias la recorren tal cual.</p>
 */
public class ListaEnlazadaAsistencias implements TAD_GestionAsistencia {

    /** Nodo de la lista simple: el dato y el enlace al siguiente nodo. */
    private static final class Nodo {
        RegistroAsistencia dato;
        Nodo siguiente;

        Nodo(RegistroAsistencia dato) {
            this.dato = dato;
        }
    }

    /** Criterios de ordenamiento disponibles. */
    private enum Criterio { ID, HORA }

    private Nodo cabeza;
    private Nodo cola;
    private int tamanio;

    // ---- Insercion ---------------------------------------------------------

    /**
     * Insercion AL FINAL: se crea el nodo y se enlaza despues de la cola
     * ({@code cola.siguiente = nuevo; cola = nuevo}). Si la lista esta vacia,
     * el nuevo nodo es a la vez cabeza y cola. O(1).
     */
    @Override
    public void insertar(RegistroAsistencia registro) {
        if (registro == null) {
            throw new IllegalArgumentException("El registro no puede ser null");
        }
        Nodo nuevo = new Nodo(registro);
        if (cabeza == null) {
            cabeza = nuevo;
        } else {
            cola.siguiente = nuevo;
        }
        cola = nuevo;
        tamanio++;
    }

    // ---- Eliminacion -------------------------------------------------------

    /**
     * Eliminacion por id: se recorre la lista con dos punteros
     * ({@code anterior}, {@code actual}). Al encontrar el id se "puentea" el
     * nodo: {@code anterior.siguiente = actual.siguiente} (o se mueve la cabeza
     * si era el primero) y se corrige la cola si era el ultimo. O(n).
     */
    @Override
    public boolean eliminarPorId(int id) {
        Nodo anterior = null;
        Nodo actual = cabeza;
        while (actual != null && actual.dato.getId() != id) {
            anterior = actual;
            actual = actual.siguiente;
        }
        if (actual == null) {
            return false;
        }
        if (anterior == null) {
            cabeza = actual.siguiente;
        } else {
            anterior.siguiente = actual.siguiente;
        }
        if (actual == cola) {
            cola = anterior;
        }
        tamanio--;
        return true;
    }

    // ---- Busqueda ----------------------------------------------------------

    /** Busqueda secuencial por id del registro. O(n). @return el registro o null. */
    public RegistroAsistencia buscarPorId(int id) {
        for (Nodo n = cabeza; n != null; n = n.siguiente) {
            if (n.dato.getId() == id) {
                return n.dato;
            }
        }
        return null;
    }

    /**
     * Busqueda secuencial por estudiante: una pasada para contar las
     * coincidencias (y dimensionar el arreglo) y otra para copiarlas. O(n).
     */
    @Override
    public RegistroAsistencia[] buscarPorEstudiante(String estudianteId) {
        int coincidencias = 0;
        for (Nodo n = cabeza; n != null; n = n.siguiente) {
            if (n.dato.getEstudianteId().equals(estudianteId)) {
                coincidencias++;
            }
        }
        RegistroAsistencia[] resultado = new RegistroAsistencia[coincidencias];
        int i = 0;
        for (Nodo n = cabeza; n != null; n = n.siguiente) {
            if (n.dato.getEstudianteId().equals(estudianteId)) {
                resultado[i++] = n.dato;
            }
        }
        return resultado;
    }

    // ---- Ordenamiento ------------------------------------------------------

    @Override
    public void ordenarPorId() {
        ordenar(Criterio.ID);
    }

    /** Ordena por fecha y hora de llegada (empates: por id). */
    public void ordenarPorHora() {
        ordenar(Criterio.HORA);
    }

    /**
     * Ordenamiento por INSERCION sobre los nodos (no copia datos a un arreglo).
     *
     * Se construye una lista ordenada nueva, inicialmente vacia. Se desengancha
     * cada nodo de la lista original, uno a uno, y se inserta en la posicion
     * que le corresponde en la lista ordenada: delante de todo si es menor que
     * la cabeza ordenada, o despues del ultimo nodo menor o igual (lo que hace
     * al algoritmo ESTABLE). Al final la cabeza pasa a ser la de la lista
     * ordenada y se recalcula la cola. O(n²) comparaciones, O(1) memoria extra.
     */
    private void ordenar(Criterio criterio) {
        Nodo ordenada = null;
        Nodo actual = cabeza;
        while (actual != null) {
            Nodo siguiente = actual.siguiente;   // se guarda antes de reenlazar
            if (ordenada == null || comparar(actual.dato, ordenada.dato, criterio) < 0) {
                actual.siguiente = ordenada;
                ordenada = actual;
            } else {
                Nodo p = ordenada;
                while (p.siguiente != null && comparar(p.siguiente.dato, actual.dato, criterio) <= 0) {
                    p = p.siguiente;
                }
                actual.siguiente = p.siguiente;
                p.siguiente = actual;
            }
            actual = siguiente;
        }
        cabeza = ordenada;
        cola = cabeza;
        while (cola != null && cola.siguiente != null) {
            cola = cola.siguiente;
        }
    }

    private static int comparar(RegistroAsistencia a, RegistroAsistencia b, Criterio criterio) {
        if (criterio == Criterio.HORA) {
            int c = a.getFecha().compareTo(b.getFecha());
            if (c != 0) {
                return c;
            }
            c = a.getHora().compareTo(b.getHora());
            if (c != 0) {
                return c;
            }
        }
        return Integer.compare(a.getId(), b.getId());
    }

    // ---- Consultas y recorrido ---------------------------------------------

    @Override
    public boolean estaVacia() {
        return cabeza == null;
    }

    @Override
    public int obtenerTamanio() {
        return tamanio;
    }

    /** Recorrido desde la cabeza siguiendo los enlaces {@code siguiente}. O(n). */
    @Override
    public RegistroAsistencia[] recorrer() {
        RegistroAsistencia[] resultado = new RegistroAsistencia[tamanio];
        int i = 0;
        for (Nodo n = cabeza; n != null; n = n.siguiente) {
            resultado[i++] = n.dato;
        }
        return resultado;
    }
}
