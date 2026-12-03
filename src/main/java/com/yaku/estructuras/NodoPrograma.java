package com.yaku.estructuras;

/**
 * Nodo del {@link ArbolProgramas}: un programa o nivel de la academia (su id
 * en la tabla {@code programas} y su nombre) y, como todo nodo de arbol
 * BINARIO, como maximo dos hijos ({@code izquierdo} y {@code derecho}).
 */
public class NodoPrograma {

    private final int id;
    private final String nombre;
    NodoPrograma izquierdo;
    NodoPrograma derecho;

    public NodoPrograma(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public int getId() { return id; }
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
