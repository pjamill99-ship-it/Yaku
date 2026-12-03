package com.yaku.repository;

import com.yaku.model.Horario;

import java.util.List;

/**
 * Acceso a datos de los horarios de los alumnos (tabla {@code horarios}).
 * Solo persistencia: la matriz de ocupacion vive en el servicio.
 */
public interface IHorarioRepository {

    /** Todos los turnos de todos los alumnos (transporte hacia la matriz). */
    List<Horario> listarTodos();

    /** Turnos de un alumno. */
    List<Horario> listarPorEstudiante(String estudianteId);

    /** Reemplaza (en una transaccion) los turnos del alumno por los dados. */
    void reemplazarDe(String estudianteId, Horario[] turnos);

    /** Cuantos turnos tiene el alumno. */
    int contarPorEstudiante(String estudianteId);
}
