package com.yaku.estructuras;

import com.yaku.model.RegistroAsistencia;

/**
 * Tipo Abstracto de Datos (TAD) para gestionar registros de asistencia.
 *
 * Define QUE operaciones ofrece la coleccion, sin decir COMO se implementan.
 * La implementacion concreta de Yaku es {@link ListaEnlazadaAsistencias}
 * (lista enlazada simple), pero podria sustituirse por otra (arreglo, arbol...)
 * sin cambiar el codigo que usa el TAD.
 *
 * <ul>
 *   <li>{@link #insertar} — agrega un registro.</li>
 *   <li>{@link #eliminarPorId} — quita el registro con ese id.</li>
 *   <li>{@link #buscarPorEstudiante} — registros de un estudiante.</li>
 *   <li>{@link #ordenarPorId} — reordena por id ascendente.</li>
 *   <li>{@link #estaVacia} / {@link #obtenerTamanio} — consultas de tamanio.</li>
 *   <li>{@link #recorrer} — todos los registros, en el orden actual.</li>
 * </ul>
 */
public interface TAD_GestionAsistencia {

    /** Agrega un registro de asistencia a la coleccion. */
    void insertar(RegistroAsistencia registro);

    /** Elimina el registro con ese id. @return true si existia. */
    boolean eliminarPorId(int id);

    /** Devuelve (en el orden actual) los registros del estudiante; arreglo vacio si no hay. */
    RegistroAsistencia[] buscarPorEstudiante(String estudianteId);

    /** Ordena la coleccion por id ascendente. */
    void ordenarPorId();

    /** @return true si no hay registros. */
    boolean estaVacia();

    /** @return la cantidad de registros. */
    int obtenerTamanio();

    /** Devuelve todos los registros en el orden actual de la coleccion. */
    RegistroAsistencia[] recorrer();
}
