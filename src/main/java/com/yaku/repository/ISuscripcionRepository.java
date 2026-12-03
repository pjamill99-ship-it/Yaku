package com.yaku.repository;

import com.yaku.model.Suscripcion;

import java.util.List;

/**
 * Acceso a datos de suscripciones (patron Repository).
 *
 * Cada estudiante tiene como mucho una suscripcion (su saldo de clases). Este es
 * el punto donde se aplica la estrategia de persistencia (MySQL/H2 o memoria);
 * no contiene reglas de negocio ni imprime nada.
 */
public interface ISuscripcionRepository {

    /** Persiste una suscripcion nueva y le asigna su id generado. */
    void guardar(Suscripcion suscripcion);

    /** Devuelve la suscripcion del estudiante, o null si no tiene. */
    Suscripcion buscarPorEstudiante(String estudianteId);

    /** Orden en que la base de datos entrega las suscripciones (lo resuelve el ORDER BY). */
    enum Orden {
        /** Por codigo de alumno ascendente (EST001, EST002, ...). */
        CODIGO_ASCENDENTE,
        /** Por codigo de alumno descendente. */
        CODIGO_DESCENDENTE,
        /** Por fecha de inicio de la suscripcion (empates: por codigo). */
        FECHA_INICIO
    }

    /** Devuelve todas las suscripciones, por codigo de alumno ascendente. */
    List<Suscripcion> listarTodas();

    /** Devuelve todas las suscripciones en el orden pedido (transporte hacia el AVL). */
    List<Suscripcion> listarOrdenadas(Orden orden);

    /** Persiste los cambios de saldo/estado de una suscripcion existente. */
    void actualizar(Suscripcion suscripcion);

    /** Elimina la suscripcion con ese id (solo para deshacer su creacion). */
    void eliminar(int id);
}
