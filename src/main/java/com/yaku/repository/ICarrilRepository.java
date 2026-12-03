package com.yaku.repository;

import com.yaku.model.AsignacionCarril;

import java.util.List;

/**
 * Acceso a datos del horario de carriles (tabla {@code carriles}).
 * Solo persistencia: la logica de la matriz vive en el servicio.
 */
public interface ICarrilRepository {

    /** Persiste la reserva de una celda (dia, turno). */
    void guardar(AsignacionCarril asignacion);

    /** Elimina la reserva de la celda (dia, turno), si existe. */
    void eliminar(int dia, int turno);

    /** Todas las celdas ocupadas (transporte hacia la matriz). */
    List<AsignacionCarril> listarTodas();

    /** Cuantas celdas tiene reservadas el estudiante. */
    int contarPorEstudiante(String estudianteId);
}
