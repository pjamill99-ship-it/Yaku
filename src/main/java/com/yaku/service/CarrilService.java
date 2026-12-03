package com.yaku.service;

import com.yaku.estructuras.MatrizCarriles;
import com.yaku.model.AsignacionCarril;
import com.yaku.repository.ICarrilRepository;

/**
 * Reglas del horario de carriles.
 *
 * Al construirse carga la tabla {@code carriles} en la {@link MatrizCarriles}
 * (Base de datos → Objetos → Estructura). Cada asignacion/liberacion se valida
 * contra la matriz y luego se persiste; la interfaz consulta solo la matriz.
 */
public class CarrilService {

    /** Desenlaces de una asignacion; el texto lo pone la vista. */
    public enum ResultadoAsignacion { ASIGNADO, OCUPADO }

    private final ICarrilRepository repositorio;
    private final MatrizCarriles matriz = new MatrizCarriles();

    public CarrilService(ICarrilRepository repositorio) {
        this.repositorio = repositorio;
        recargar();
    }

    /** Vuelve a cargar la matriz desde la base de datos. */
    public final void recargar() {
        matriz.limpiar();
        for (AsignacionCarril a : repositorio.listarTodas()) {
            matriz.asignar(a.dia(), a.turno(), a.estudianteId());
        }
    }

    /** Reserva el carril (dia, turno) para el estudiante, si esta libre. */
    public ResultadoAsignacion asignar(int dia, int turno, String estudianteId) {
        if (!matriz.asignar(dia, turno, estudianteId)) {
            return ResultadoAsignacion.OCUPADO;
        }
        try {
            repositorio.guardar(new AsignacionCarril(dia, turno, estudianteId));
        } catch (RuntimeException e) {
            matriz.liberar(dia, turno);   // se deshace en memoria si fallo la BD
            throw e;
        }
        return ResultadoAsignacion.ASIGNADO;
    }

    /** Libera el carril (dia, turno). @return el id que lo ocupaba, o null. */
    public String liberar(int dia, int turno) {
        String anterior = matriz.consultar(dia, turno);
        if (anterior != null) {
            repositorio.eliminar(dia, turno);
            matriz.liberar(dia, turno);
        }
        return anterior;
    }

    /** Matriz en memoria (solo lectura desde la vista). */
    public MatrizCarriles matriz() {
        return matriz;
    }
}
