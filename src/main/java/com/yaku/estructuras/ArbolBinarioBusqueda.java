package com.yaku.estructuras;

import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * Arbol binario de busqueda (BST) generico, ordenado por una clave de tipo
 * {@code String} que se extrae de cada valor.
 *
 * Implementacion propia (no usa {@code TreeMap}/{@code TreeSet} ni listas de
 * {@code java.util}) para el curso de Algoritmos y Estructuras de Datos.
 * Propiedad de orden: para todo nodo, las claves de su subarbol izquierdo son
 * menores y las de su subarbol derecho, mayores. Ofrece:
 * <ul>
 *   <li>{@link #insertar} / {@link #eliminar} / {@link #buscar} — O(h), con h
 *       la altura (O(log n) si esta equilibrado, O(n) en el peor caso).</li>
 *   <li>{@link #enOrden} — recorrido inorden: devuelve los valores ORDENADOS.</li>
 *   <li>{@link #preorden} / {@link #postorden} — los otros dos recorridos en profundidad.</li>
 *   <li>{@link #altura} — O(n).</li>
 *   <li>{@link #buscarPorPrefijo} — busqueda por prefijo con poda de ramas.</li>
 *   <li>{@link #dibujar} — posiciones de cada nodo para dibujarlo en la GUI.</li>
 * </ul>
 * Los recorridos devuelven arreglos {@code T[]} creados con la fabrica que se
 * pasa al constructor (p. ej. {@code Estudiante[]::new}).
 *
 * En Yaku es el indice de estudiantes ordenado por "apellido nombre id".
 *
 * Se asume que las claves son unicas; si se inserta una clave ya existente se
 * reemplaza el valor asociado sin alterar la estructura.
 */
public class ArbolBinarioBusqueda<T> {

    private final class Nodo {
        String clave;
        T valor;
        Nodo izquierdo;
        Nodo derecho;

        Nodo(String clave, T valor) {
            this.clave = clave;
            this.valor = valor;
        }
    }

    private final Function<T, String> claveDe;
    private final IntFunction<T[]> fabrica;
    private Nodo raiz;
    private int tamano;

    /**
     * @param claveDe funcion que obtiene la clave de ordenamiento de cada valor.
     * @param fabrica crea arreglos del tipo de los valores (para los recorridos).
     */
    public ArbolBinarioBusqueda(Function<T, String> claveDe, IntFunction<T[]> fabrica) {
        this.claveDe = claveDe;
        this.fabrica = fabrica;
    }

    public int tamano() {
        return tamano;
    }

    public boolean estaVacio() {
        return raiz == null;
    }

    // ---- Insercion -------------------------------------------------------

    public void insertar(T valor) {
        raiz = insertar(raiz, claveDe.apply(valor), valor);
    }

    private Nodo insertar(Nodo n, String clave, T valor) {
        if (n == null) {
            tamano++;
            return new Nodo(clave, valor);
        }
        int cmp = clave.compareTo(n.clave);
        if (cmp < 0) {
            n.izquierdo = insertar(n.izquierdo, clave, valor);
        } else if (cmp > 0) {
            n.derecho = insertar(n.derecho, clave, valor);
        } else {
            n.valor = valor; // clave existente: se reemplaza el valor
        }
        return n;
    }

    // ---- Eliminacion -----------------------------------------------------

    /** @return true si existia un nodo con esa clave y fue eliminado. */
    public boolean eliminar(String clave) {
        int antes = tamano;
        raiz = eliminar(raiz, clave);
        return tamano < antes;
    }

    private Nodo eliminar(Nodo n, String clave) {
        if (n == null) {
            return null;
        }
        int cmp = clave.compareTo(n.clave);
        if (cmp < 0) {
            n.izquierdo = eliminar(n.izquierdo, clave);
        } else if (cmp > 0) {
            n.derecho = eliminar(n.derecho, clave);
        } else {
            tamano--;
            // Casos 1 y 2: cero o un hijo.
            if (n.izquierdo == null) return n.derecho;
            if (n.derecho == null) return n.izquierdo;
            // Caso 3: dos hijos. Se reemplaza por el sucesor en-orden
            // (el minimo del subarbol derecho) y se elimina ese sucesor.
            Nodo sucesor = minimo(n.derecho);
            n.clave = sucesor.clave;
            n.valor = sucesor.valor;
            n.derecho = eliminarMinimo(n.derecho);
        }
        return n;
    }

    private Nodo minimo(Nodo n) {
        while (n.izquierdo != null) {
            n = n.izquierdo;
        }
        return n;
    }

    /** Elimina el nodo minimo del subarbol sin tocar el contador (ya ajustado). */
    private Nodo eliminarMinimo(Nodo n) {
        if (n.izquierdo == null) {
            return n.derecho;
        }
        n.izquierdo = eliminarMinimo(n.izquierdo);
        return n;
    }

    // ---- Busqueda --------------------------------------------------------

    /** Busqueda exacta por clave. @return el valor, o null si no existe. */
    public T buscar(String clave) {
        Nodo n = raiz;
        while (n != null) {
            int cmp = clave.compareTo(n.clave);
            if (cmp < 0) n = n.izquierdo;
            else if (cmp > 0) n = n.derecho;
            else return n.valor;
        }
        return null;
    }

    /**
     * Devuelve, ordenados, todos los valores cuya clave empieza por {@code prefijo}.
     * Poda las ramas que no pueden contener coincidencias, evitando recorrer todo
     * el arbol. Se hacen dos pasadas con la misma poda: la primera cuenta las
     * coincidencias (para crear el arreglo exacto) y la segunda las copia.
     */
    public T[] buscarPorPrefijo(String prefijo) {
        int cantidad = buscarPorPrefijo(raiz, prefijo, null, new int[1]);
        T[] resultado = fabrica.apply(cantidad);
        buscarPorPrefijo(raiz, prefijo, resultado, new int[1]);
        return resultado;
    }

    /**
     * Recorre (con poda) las coincidencias en inorden. Si {@code acc} es null
     * solo las cuenta; si no, las copia en {@code acc[pos[0]++]}.
     * @return la cantidad de coincidencias del subarbol.
     */
    private int buscarPorPrefijo(Nodo n, String prefijo, T[] acc, int[] pos) {
        if (n == null) {
            return 0;
        }
        if (n.clave.startsWith(prefijo)) {
            // Este nodo coincide; ambos subarboles pueden tener coincidencias.
            int c = buscarPorPrefijo(n.izquierdo, prefijo, acc, pos);
            if (acc != null) {
                acc[pos[0]++] = n.valor;
            }
            return c + 1 + buscarPorPrefijo(n.derecho, prefijo, acc, pos);
        } else if (prefijo.compareTo(n.clave) < 0) {
            // El prefijo es menor: las coincidencias solo pueden estar a la izquierda.
            return buscarPorPrefijo(n.izquierdo, prefijo, acc, pos);
        } else {
            // El prefijo es mayor: las coincidencias solo pueden estar a la derecha.
            return buscarPorPrefijo(n.derecho, prefijo, acc, pos);
        }
    }

    // ---- Recorridos (devuelven arreglos propios) -------------------------

    /** Recorrido INORDEN (izq, raiz, der): todos los valores ordenados por clave. O(n). */
    public T[] enOrden() {
        T[] acc = fabrica.apply(tamano);
        enOrden(raiz, acc, new int[1]);
        return acc;
    }

    /** Alias de {@link #enOrden()} con el nombre usado en los demas arboles. */
    public T[] inorden() {
        return enOrden();
    }

    private void enOrden(Nodo n, T[] acc, int[] pos) {
        if (n == null) {
            return;
        }
        enOrden(n.izquierdo, acc, pos);
        acc[pos[0]++] = n.valor;
        enOrden(n.derecho, acc, pos);
    }

    /** Recorrido PREORDEN (raiz, izq, der). O(n). */
    public T[] preorden() {
        T[] acc = fabrica.apply(tamano);
        preorden(raiz, acc, new int[1]);
        return acc;
    }

    private void preorden(Nodo n, T[] acc, int[] pos) {
        if (n == null) {
            return;
        }
        acc[pos[0]++] = n.valor;
        preorden(n.izquierdo, acc, pos);
        preorden(n.derecho, acc, pos);
    }

    /** Recorrido POSTORDEN (izq, der, raiz). O(n). */
    public T[] postorden() {
        T[] acc = fabrica.apply(tamano);
        postorden(raiz, acc, new int[1]);
        return acc;
    }

    private void postorden(Nodo n, T[] acc, int[] pos) {
        if (n == null) {
            return;
        }
        postorden(n.izquierdo, acc, pos);
        postorden(n.derecho, acc, pos);
        acc[pos[0]++] = n.valor;
    }

    // ---- Altura y dibujo -------------------------------------------------

    /**
     * Altura del arbol: vacio = 0, una hoja = 1;
     * altura(n) = 1 + max(altura(izq), altura(der)). O(n).
     */
    public int altura() {
        return altura(raiz);
    }

    private int altura(Nodo n) {
        return n == null ? 0 : 1 + Math.max(altura(n.izquierdo), altura(n.derecho));
    }

    /**
     * Calcula la posicion de cada nodo para dibujarlo (ver {@link PosicionNodo}):
     * el indice del arreglo se asigna en preorden y la columna en inorden. O(n).
     *
     * @param etiqueta texto a mostrar en cada nodo (p. ej. el apellido).
     */
    public PosicionNodo[] dibujar(Function<T, String> etiqueta) {
        PosicionNodo[] salida = new PosicionNodo[tamano];
        ubicar(raiz, 0, -1, salida, new int[1], new int[1], etiqueta);
        return salida;
    }

    private void ubicar(Nodo n, int nivel, int padre, PosicionNodo[] salida,
                        int[] indice, int[] columna, Function<T, String> etiqueta) {
        if (n == null) {
            return;
        }
        int mio = indice[0]++;
        ubicar(n.izquierdo, nivel + 1, mio, salida, indice, columna, etiqueta);
        salida[mio] = new PosicionNodo(etiqueta.apply(n.valor), null, columna[0]++, nivel, padre);
        ubicar(n.derecho, nivel + 1, mio, salida, indice, columna, etiqueta);
    }
}
