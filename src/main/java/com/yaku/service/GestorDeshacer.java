package com.yaku.service;

import com.yaku.estructuras.PilaAcciones;

/**
 * Historial de acciones reversibles, respaldado por una {@link PilaAcciones}
 * de {@link Comando}. La ultima accion registrada es la primera en poder
 * deshacerse (LIFO).
 *
 * La vista registra un comando tras cada accion exitosa ({@code push}) y,
 * cuando el usuario pide deshacer, consulta la cima ({@code peek}), la revierte
 * y solo si la reversion tuvo exito la saca de la pila ({@code pop}). Asi una
 * reversion fallida no pierde la accion del historial.
 */
public class GestorDeshacer {

    private final PilaAcciones<Comando> historial = new PilaAcciones<>();

    /** Apila una accion ya realizada junto con su forma de revertirse. */
    public void registrar(Comando comando) {
        historial.push(comando);
    }

    /** @return true si hay al menos una accion que se pueda deshacer. */
    public boolean hayAcciones() {
        return !historial.estaVacia();
    }

    /** Cantidad de acciones en la pila. */
    public int cantidad() {
        return historial.tamanio();
    }

    /**
     * Acciones en el historial, de la mas reciente (cima, proxima a deshacerse)
     * a la mas antigua, en un arreglo. Solo para mostrar; no modifica la pila.
     */
    public Comando[] acciones() {
        return historial.contenido(Comando[]::new);
    }

    /** Representacion textual de la pila (cima → fondo), para la vista. */
    public String visualizar() {
        return historial.visualizar();
    }

    /**
     * Descripcion de la accion que se desharia a continuacion, o {@code null}
     * si no hay ninguna. Sirve para el rotulo del menu.
     */
    public String descripcionPendiente() {
        return historial.estaVacia() ? null : historial.peek().descripcion();
    }

    /**
     * Revierte la accion de la cima y, si lo logra, la desapila y la devuelve.
     * Si la reversion lanza una excepcion, la accion permanece en la pila.
     * @throws IllegalStateException si no hay acciones que deshacer.
     */
    public Comando deshacer() {
        Comando comando = historial.peek();
        comando.deshacer();
        historial.pop();
        return comando;
    }
}
