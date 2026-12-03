package com.yaku.estructuras;

/**
 * Coordenadas logicas de un nodo de arbol binario para dibujarlo.
 *
 * Los arboles de Yaku ({@link ArbolProgramas}, {@link ArbolBinarioBusqueda} y
 * {@link ArbolAVLSuscripciones}) calculan estas posiciones con un recorrido y
 * la interfaz grafica solo las traduce a pixeles (asi el paquete de
 * estructuras no depende de JavaFX):
 * <ul>
 *   <li>{@code columna}: posicion del nodo en el recorrido INORDEN (0, 1, 2...).
 *       Como en el inorden todo el subarbol izquierdo va antes que el nodo y el
 *       derecho despues, usarla como coordenada X garantiza que no haya
 *       cruces ni solapamientos.</li>
 *   <li>{@code nivel}: profundidad (raiz = 0); es la coordenada Y.</li>
 *   <li>{@code padre}: indice (en el mismo arreglo) del nodo padre, o -1 en la
 *       raiz; con el se dibujan las aristas.</li>
 *   <li>{@code detalle}: texto secundario opcional (p. ej. "FE=+1").</li>
 * </ul>
 */
public final class PosicionNodo {

    private final String etiqueta;
    private final String detalle;
    private final int columna;
    private final int nivel;
    private final int padre;

    public PosicionNodo(String etiqueta, String detalle, int columna, int nivel, int padre) {
        this.etiqueta = etiqueta;
        this.detalle = detalle;
        this.columna = columna;
        this.nivel = nivel;
        this.padre = padre;
    }

    public String etiqueta() { return etiqueta; }
    public String detalle() { return detalle; }
    public int columna() { return columna; }
    public int nivel() { return nivel; }
    public int padre() { return padre; }
}
