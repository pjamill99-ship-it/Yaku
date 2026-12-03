package com.yaku.model;

/**
 * Celda ocupada del horario de carriles: el carril del {@code dia} (0 = lunes
 * .. 5 = sabado) y {@code turno} (0..3) reservado para un estudiante.
 * Es el objeto de transporte entre la tabla {@code carriles} y la
 * {@link com.yaku.estructuras.MatrizCarriles}.
 */
public record AsignacionCarril(int dia, int turno, String estudianteId) {
}
