package com.yaku.repository;

import com.yaku.model.RegistroAsistencia;

import java.time.LocalDate;
import java.util.List;

/**
 * Acceso a datos de asistencias (patron Repository).
 *
 * Punto donde se aplica la estrategia de persistencia (MySQL o memoria).
 * Solo lee y escribe registros: ni reglas de negocio ni salida por consola.
 */
public interface IAsistenciaRepository {

    /** Persiste un registro de asistencia y le asigna su id generado. */
    void guardar(RegistroAsistencia asistencia);

    /** Elimina el registro de asistencia con ese id (anulacion). */
    void eliminar(int id);

    /**
     * Devuelve las asistencias de la fecha indicada en orden de registro (id).
     * El ordenamiento por hora lo hace el servicio con la lista enlazada propia.
     */
    List<RegistroAsistencia> listarPorFecha(LocalDate fecha);

    /** Devuelve todas las asistencias del estudiante, de la mas antigua a la mas reciente. */
    List<RegistroAsistencia> listarPorEstudiante(String estudianteId);

    /** Cuantas asistencias tiene registradas el estudiante. */
    int contarPorEstudiante(String estudianteId);
}
