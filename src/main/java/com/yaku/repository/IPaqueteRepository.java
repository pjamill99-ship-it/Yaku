package com.yaku.repository;

import com.yaku.model.Paquete;

import java.util.List;

/**
 * Acceso a datos del catalogo de paquetes (tabla {@code paquetes}).
 * Solo persistencia: el arreglo {@code CatalogoPaquetes} vive en el servicio.
 */
public interface IPaqueteRepository {

    /** Paquetes en el orden de su posicion en el catalogo (transporte hacia el arreglo). */
    List<Paquete> listarTodos();

    /**
     * Reemplaza el contenido de la tabla por los paquetes dados, en ese orden
     * (las posiciones del arreglo se conservan como orden de los ids).
     */
    void reemplazarTodos(Paquete[] paquetes);
}
