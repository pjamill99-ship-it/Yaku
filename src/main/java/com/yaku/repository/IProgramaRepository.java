package com.yaku.repository;

import com.yaku.model.Programa;

import java.util.List;

/** Acceso a datos del arbol de programas (tabla {@code programas}). */
public interface IProgramaRepository {

    /** Todos los programas por id ascendente (un padre siempre antes que sus hijos). */
    List<Programa> listarTodos();

    /**
     * Persiste un programa nuevo (el id del parametro se ignora).
     * @return el id generado.
     */
    int guardar(String nombre, Integer padreId, String lado);

    /** Elimina el programa con ese id. */
    void eliminar(int id);
}
