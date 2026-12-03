package com.yaku.model;

/**
 * Turno semanal de un alumno: el {@code dia} (0 = lunes .. 5 = sabado) y el
 * {@code turno} (0..3) en que asiste. Es el objeto de transporte entre la
 * tabla {@code horarios} y la {@link com.yaku.estructuras.MatrizHorarios}.
 */
public record Horario(String estudianteId, int dia, int turno) {
}
