package com.yaku.estructuras;

/**
 * Nodo del {@link ArbolProgramas}: el nombre de un programa o nivel de la
 * academia y, como todo nodo de arbol BINARIO, como maximo dos hijos
 * ({@code izquierdo} y {@code derecho}).
 */
public class NodoPrograma {

    private final String nombre;
    NodoPrograma izquierdo;
    NodoPrograma derecho;

    public NodoPrograma(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() { return nombre; }
    public NodoPrograma getIzquierdo() { return izquierdo; }
    public NodoPrograma getDerecho() { return derecho; }

    /** @return true si no tiene hijos. */
    public boolean esHoja() {
        return izquierdo == null && derecho == null;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
