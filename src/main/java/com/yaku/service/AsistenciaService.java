package com.yaku.service;

import com.yaku.estructuras.ListaDobleHistorial;
import com.yaku.estructuras.ListaEnlazadaAsistencias;
import com.yaku.model.RegistroAsistencia;
import com.yaku.model.Suscripcion;
import com.yaku.repository.IAsistenciaRepository;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Reglas de negocio de las asistencias.
 *
 * Decide cuando se puede registrar una asistencia (la suscripcion debe estar
 * ACTIVA y con clases disponibles), persiste el registro y consume una clase
 * delegando esa parte en {@link SuscripcionService}. No sabe si los datos van a
 * MySQL o a memoria, y nunca imprime: devuelve resultados para que lo haga la vista.
 */
public class AsistenciaService {

    /** Desenlaces posibles de un registro, sin texto: el texto lo pone la vista. */
    public enum Resultado { REGISTRADA, SIN_SUSCRIPCION_ACTIVA, SIN_CLASES }

    /** Resultado de registrar: que paso y, si se registro, el detalle. */
    public record Registro(Resultado resultado, RegistroAsistencia asistencia,
                           int clasesRestantes, boolean agotada) {}

    private final IAsistenciaRepository repositorio;
    private final SuscripcionService suscripcionService;

    public AsistenciaService(IAsistenciaRepository repositorio, SuscripcionService suscripcionService) {
        this.repositorio = repositorio;
        this.suscripcionService = suscripcionService;
    }

    public Registro registrar(String estudianteId) {
        Suscripcion activa = suscripcionService.obtenerActiva(estudianteId);
        if (activa == null) {
            return new Registro(Resultado.SIN_SUSCRIPCION_ACTIVA, null, 0, false);
        }
        if (activa.getClasesRestantes() <= 0) {
            return new Registro(Resultado.SIN_CLASES, null, 0, false);
        }

        RegistroAsistencia asistencia = new RegistroAsistencia(
                0, estudianteId, LocalDate.now(), LocalTime.now().withNano(0));
        repositorio.guardar(asistencia);

        // Solo tras guardar con exito se consume la clase.
        boolean agotada = suscripcionService.registrarUsoClase(activa);
        return new Registro(Resultado.REGISTRADA, asistencia, activa.getClasesRestantes(), agotada);
    }

    /**
     * Asistencias de hoy en una {@link ListaEnlazadaAsistencias}: se insertan
     * al final en el orden en que llegan de la base de datos (por id) y luego se
     * ordenan por hora con el ordenamiento por insercion propio de la lista.
     */
    public ListaEnlazadaAsistencias listarDelDia() {
        ListaEnlazadaAsistencias lista = new ListaEnlazadaAsistencias();
        for (RegistroAsistencia a : repositorio.listarPorFecha(LocalDate.now())) {
            lista.insertar(a);
        }
        lista.ordenarPorHora();
        return lista;
    }

    /**
     * Historial completo de un alumno en una {@link ListaDobleHistorial}
     * (de la asistencia mas antigua a la mas reciente), con el cursor ubicado
     * en la ultima para empezar a navegar hacia atras.
     */
    public ListaDobleHistorial historialDe(String estudianteId) {
        ListaDobleHistorial historial = new ListaDobleHistorial(estudianteId);
        for (RegistroAsistencia a : repositorio.listarPorEstudiante(estudianteId)) {
            historial.insertarAlFinal(a);
        }
        historial.irAlFinal();
        return historial;
    }
}
