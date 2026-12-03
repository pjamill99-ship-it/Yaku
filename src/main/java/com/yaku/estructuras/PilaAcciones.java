package com.yaku.estructuras;

import java.util.function.IntFunction;

/**
 * PILA (LIFO) de acciones reversibles del sistema: es la estructura que
 * respalda el "deshacer" de Yaku.
 *
 * Extiende la {@link Pila} enlazada propia y expone las operaciones con los
 * nombres clasicos del TAD Pila:
 * <ul>
 *   <li>{@link #push} — apila una accion en la cima. O(1).</li>
 *   <li>{@link #pop} — desapila y devuelve la cima. O(1).</li>
 *   <li>{@link #peek} — consulta la cima sin sacarla. O(1).</li>
 *   <li>{@link #estaVacia} / {@link #tamanio}. O(1).</li>
 *   <li>{@link #visualizar} — representacion textual de cima a fondo. O(n).</li>
 * </ul>
 * {@code pop} y {@code peek} lanzan {@link IllegalStateException} si la pila
 * esta vacia (subdesbordamiento).
 *
 * @param <T> tipo de las acciones apiladas (en Yaku, {@code Comando}).
 */
public class PilaAcciones<T> extends Pila<T> {

    /** Apila la accion en la cima. */
    public void push(T accion) {
        apilar(accion);
    }

    /**
     * Saca y devuelve la accion de la cima.
     * @throws IllegalStateException si la pila esta vacia.
     */
    public T pop() {
        return desapilar();
    }

    /**
     * Devuelve la accion de la cima sin sacarla.
     * @throws IllegalStateException si la pila esta vacia.
     */
    public T peek() {
        return cima();
    }

    /** Cantidad de acciones apiladas. */
    public int tamanio() {
        return tamano();
    }

    /** Acciones de la cima al fondo (arreglo propio, no modifica la pila). */
    public T[] contenido(IntFunction<T[]> fabrica) {
        return aLista(fabrica);
    }

    /**
     * Representacion de la pila de la cima al fondo, por ejemplo:
     * {@code "CIMA → [Registro de EST011] → [Edicion de EST003] → FONDO"}.
     * Usa el {@code toString()} de cada accion. O(n).
     */
    public String visualizar() {
        if (estaVacia()) {
            return "CIMA → (pila vacía) ← FONDO";
        }
        // Dentro del codigo generico T[] se borra a Object[], por eso basta un Object[].
        @SuppressWarnings("unchecked")
        T[] elementos = aLista(n -> (T[]) new Object[n]);
        StringBuilder sb = new StringBuilder("CIMA");
        for (T e : elementos) {
            sb.append(" → [").append(e).append(']');
        }
        return sb.append(" → FONDO").toString();
    }
}
