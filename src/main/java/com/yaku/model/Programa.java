package com.yaku.model;

/**
 * Fila de la tabla {@code programas}: un nodo del arbol de programas y
 * niveles. {@code padreId} y {@code lado} son null en la raiz. Es el objeto de
 * transporte entre la base de datos y {@link com.yaku.estructuras.ArbolProgramas}.
 */
public record Programa(int id, String nombre, Integer padreId, String lado) {
}
