package com.yaku.service;

import com.yaku.estructuras.ArbolProgramas;

/**
 * Mantiene el {@link ArbolProgramas} (programas y niveles de la academia)
 * durante la sesion, para que los cambios hechos en la pestana Estructuras se
 * conserven al cambiar de pestana.
 */
public class ProgramaService {

    private ArbolProgramas arbol = ArbolProgramas.crearProgramasYaku();

    public ArbolProgramas arbol() {
        return arbol;
    }

    /** Vuelve a la estructura de programas original de la academia. */
    public void restablecer() {
        arbol = ArbolProgramas.crearProgramasYaku();
    }
}
