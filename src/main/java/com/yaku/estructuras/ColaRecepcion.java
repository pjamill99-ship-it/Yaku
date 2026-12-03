package com.yaku.estructuras;

import java.util.function.IntFunction;
import java.util.function.Predicate;

/**
 * COLA (FIFO: primero en entrar, primero en salir) implementada con nodos
 * enlazados y dos referencias: {@code frente} (por donde se atiende) y
 * {@code fin} (por donde se encola).
 *
 * <pre>
 *  dequeue ◀── frente [A]──▶[B]──▶[C] fin ◀── enqueue
 * </pre>
 *
 * <ul>
 *   <li>{@link #enqueue} — enlaza el nuevo nodo despues de {@code fin}. O(1).</li>
 *   <li>{@link #dequeue} — retira el nodo de {@code frente}. O(1).</li>
 *   <li>{@link #frente} — consulta sin retirar. O(1).</li>
 *   <li>{@link #recorrer} — copia de frente a fin, sin modificar la cola. O(n).</li>
 * </ul>
 * {@code dequeue} y {@code frente} lanzan {@link IllegalStateException} si la
 * cola esta vacia.
 *
 * <p>En Yaku modela la fila de espera de la recepcion: "Llega alumno" encola y
 * "Atender siguiente" desencola y registra la asistencia. Es generica, por lo
 * que tambien la usa el recorrido en anchura (BFS) de {@link GrafoDirigido}.</p>
 *
 * @param <T> tipo de los elementos en espera.
 */
public class ColaRecepcion<T> {

    private static final class Nodo<T> {
        final T dato;
        Nodo<T> siguiente;

        Nodo(T dato) {
            this.dato = dato;
        }
    }

    private Nodo<T> frente;
    private Nodo<T> fin;
    private int tamanio;

    /** Encola al final de la fila. O(1). */
    public void enqueue(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        if (fin == null) {
            frente = nuevo;          // cola vacia: el nuevo es frente y fin
        } else {
            fin.siguiente = nuevo;
        }
        fin = nuevo;
        tamanio++;
    }

    /**
     * Retira y devuelve el elemento del frente. O(1).
     * @throws IllegalStateException si la cola esta vacia.
     */
    public T dequeue() {
        if (frente == null) {
            throw new IllegalStateException("La cola esta vacia");
        }
        T dato = frente.dato;
        frente = frente.siguiente;
        if (frente == null) {
            fin = null;              // se vacio: fin tambien debe quedar en null
        }
        tamanio--;
        return dato;
    }

    /**
     * Devuelve el elemento del frente sin retirarlo. O(1).
     * @throws IllegalStateException si la cola esta vacia.
     */
    public T frente() {
        if (frente == null) {
            throw new IllegalStateException("La cola esta vacia");
        }
        return frente.dato;
    }

    public boolean estaVacia() {
        return frente == null;
    }

    public int tamanio() {
        return tamanio;
    }

    /**
     * Recorre la cola de frente a fin y devuelve sus elementos en un arreglo,
     * sin modificarla. O(n).
     * @param fabrica crea el arreglo del tipo adecuado (p. ej. {@code Llegada[]::new}).
     */
    public T[] recorrer(IntFunction<T[]> fabrica) {
        T[] arreglo = fabrica.apply(tamanio);
        int i = 0;
        for (Nodo<T> n = frente; n != null; n = n.siguiente) {
            arreglo[i++] = n.dato;
        }
        return arreglo;
    }

    /** Busqueda secuencial: true si algun elemento cumple la condicion. O(n). */
    public boolean contiene(Predicate<T> condicion) {
        for (Nodo<T> n = frente; n != null; n = n.siguiente) {
            if (condicion.test(n.dato)) {
                return true;
            }
        }
        return false;
    }
}
