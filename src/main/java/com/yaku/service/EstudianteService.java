package com.yaku.service;

import com.yaku.estructuras.ArbolBinarioBusqueda;
import com.yaku.model.Estudiante;
import com.yaku.model.Suscripcion;
import com.yaku.repository.IAsistenciaRepository;
import com.yaku.repository.IHorarioRepository;
import com.yaku.repository.IEstudianteRepository;

import java.text.Normalizer;
import java.util.List;

/**
 * Reglas de negocio de los estudiantes.
 *
 * Aqui vive la unica regla del dominio: la generacion del id correlativo
 * ("EST001", "EST002", ...). No sabe si los datos van a MySQL o a memoria
 * —depende solo de {@link IEstudianteRepository}— y nunca imprime: devuelve
 * datos para que la vista decida que mostrar.
 *
 * Mantiene ademas un indice en memoria (arbol binario de busqueda) ordenado
 * por nombre, que se sincroniza en cada alta/edicion/baja. El listado ordenado
 * y la busqueda por nombre se resuelven con ese arbol.
 */
public class EstudianteService {

    /**
     * Desenlaces posibles de una eliminacion; el texto lo pone la vista.
     * {@code TIENE_REGISTROS_ASOCIADOS}: el alumno tiene historial (suscripcion
     * agotada o cancelada, asistencias u horarios) que lo referencia
     * por clave foranea; se bloquea para no perder ese historial.
     */
    public enum ResultadoEliminacion {
        ELIMINADO, NO_EXISTE, TIENE_SUSCRIPCION_ACTIVA, TIENE_REGISTROS_ASOCIADOS
    }

    private final IEstudianteRepository repositorio;
    private final SuscripcionService suscripcionService;
    private final IAsistenciaRepository asistenciaRepositorio;
    private final IHorarioRepository horarioRepositorio;

    /** Indice ordenado por "apellido nombre id" para busqueda y listado. */
    private final ArbolBinarioBusqueda<Estudiante> indicePorNombre =
            new ArbolBinarioBusqueda<>(EstudianteService::claveNombre, Estudiante[]::new);

    public EstudianteService(IEstudianteRepository repositorio, SuscripcionService suscripcionService,
                             IAsistenciaRepository asistenciaRepositorio,
                             IHorarioRepository horarioRepositorio) {
        this.repositorio = repositorio;
        this.suscripcionService = suscripcionService;
        this.asistenciaRepositorio = asistenciaRepositorio;
        this.horarioRepositorio = horarioRepositorio;
        // Se carga el indice con lo que ya exista en el repositorio. El
        // repositorio los entrega ORDENADOS por apellido: insertarlos en ese
        // orden degeneraria el ABB en una lista (altura n). Por eso se inserta
        // primero la mediana y luego, recursivamente, las medianas de cada
        // mitad, lo que deja el arbol equilibrado (altura ~ log2 n).
        List<Estudiante> ordenados = repositorio.listarTodos();   // transporte JDBC
        insertarMedianas(ordenados, 0, ordenados.size() - 1);
    }

    /** Inserta la mediana de [ini, fin] y luego las de cada mitad. O(n log n). */
    private void insertarMedianas(List<Estudiante> ordenados, int ini, int fin) {
        if (ini > fin) {
            return;
        }
        int medio = (ini + fin) / 2;
        indicePorNombre.insertar(ordenados.get(medio));
        insertarMedianas(ordenados, ini, medio - 1);
        insertarMedianas(ordenados, medio + 1, fin);
    }

    /** Registra un estudiante con id autogenerado y lo devuelve ya persistido. */
    public Estudiante registrar(String nombre, String apellido, String telefono) {
        return registrar(nombre, apellido, telefono, null);
    }

    /** Registra un estudiante en un nivel del arbol de programas ({@code nivelId} puede ser null). */
    public Estudiante registrar(String nombre, String apellido, String telefono, Integer nivelId) {
        Estudiante nuevo = new Estudiante(generarNuevoId(), nombre, apellido, telefono, nivelId);
        repositorio.guardar(nuevo);
        indicePorNombre.insertar(nuevo);
        return nuevo;
    }

    /** Actualiza los datos de un estudiante. Devuelve el estudiante actualizado, o null si no existe. */
    public Estudiante editar(String id, String nombre, String apellido, String telefono) {
        Estudiante actual = repositorio.buscarPorId(id);
        return actual == null ? null : editar(id, nombre, apellido, telefono, actual.getNivelId());
    }

    /** Actualiza datos y nivel del estudiante. Devuelve el estudiante actualizado, o null si no existe. */
    public Estudiante editar(String id, String nombre, String apellido, String telefono, Integer nivelId) {
        Estudiante actual = repositorio.buscarPorId(id);
        if (actual == null) {
            return null;
        }
        // Se quita del indice con la clave vieja antes de mutar el estudiante.
        indicePorNombre.eliminar(claveNombre(actual));
        actual.setNombre(nombre);
        actual.setApellido(apellido);
        actual.setTelefono(telefono);
        actual.setNivelId(nivelId);
        repositorio.actualizar(actual);
        // Se reinserta con la clave nueva.
        indicePorNombre.insertar(actual);
        return actual;
    }

    /**
     * Elimina un estudiante solo si nada lo referencia en la base de datos.
     *
     * Antes se intentaba el DELETE con cualquier suscripcion que no fuera
     * ACTIVA y fallaba por la clave foranea (suscripciones, asistencias y
     * horarios apuntan a estudiantes). Ahora se verifica primero y se devuelve
     * un resultado claro para la vista.
     */
    public ResultadoEliminacion eliminar(String id) {
        Estudiante actual = repositorio.buscarPorId(id);
        if (actual == null) {
            return ResultadoEliminacion.NO_EXISTE;
        }
        if (suscripcionService.obtenerActiva(id) != null) {
            return ResultadoEliminacion.TIENE_SUSCRIPCION_ACTIVA;
        }
        if (tieneRegistrosAsociados(id)) {
            return ResultadoEliminacion.TIENE_REGISTROS_ASOCIADOS;
        }
        repositorio.eliminar(id);
        indicePorNombre.eliminar(claveNombre(actual));
        return ResultadoEliminacion.ELIMINADO;
    }

    /** Cantidad de estudiantes registrados (tamanio del arbol indice). */
    public int cantidad() {
        return indicePorNombre.tamano();
    }

    /**
     * Clave para ordenar por alumno ("apellido nombre", sin tildes ni
     * mayusculas); el codigo si el alumno no existe. La usa el orden "por
     * alumno" de la lista de asistencias del dia.
     */
    public String claveOrdenAlumno(String id) {
        Estudiante e = repositorio.buscarPorId(id);
        return e == null ? id : normalizar(e.getApellido()) + " " + normalizar(e.getNombre()) + " " + id;
    }

    /** Devuelve el estudiante con ese id, o null si no existe. */
    public Estudiante buscarPorId(String id) {
        return repositorio.buscarPorId(id);
    }

    /**
     * Vuelve a dar de alta un estudiante que fue eliminado, con su mismo id y
     * datos. Uso interno del "deshacer" de una eliminacion; no aplica reglas.
     */
    public void restaurar(Estudiante e) {
        repositorio.guardar(e);
        indicePorNombre.insertar(e);
    }

    /**
     * Quita un estudiante recien registrado sin validar reglas de negocio.
     * Uso interno del "deshacer" de un registro (revierte al estado previo,
     * en el que el estudiante no existia).
     */
    public void descartar(Estudiante e) {
        if (tieneRegistrosAsociados(e.getId())) {
            throw new IllegalStateException("No se puede deshacer el registro de " + e.getId()
                    + ": el alumno ya tiene " + resumenRegistrosAsociados(e.getId())
                    + ". La acción se mantiene en el historial.");
        }
        repositorio.eliminar(e.getId());
        indicePorNombre.eliminar(claveNombre(e));
    }

    /** true si el alumno tiene suscripcion (en cualquier estado), asistencias u horarios. */
    public boolean tieneRegistrosAsociados(String id) {
        return suscripcionService.obtenerSuscripcion(id) != null
                || asistenciaRepositorio.contarPorEstudiante(id) > 0
                || horarioRepositorio.contarPorEstudiante(id) > 0;
    }

    /**
     * Texto con lo que referencia al alumno, p. ej.
     * "una suscripción CANCELADA, 3 asistencia(s) y 2 turno(s) en su horario".
     */
    public String resumenRegistrosAsociados(String id) {
        Suscripcion s = suscripcionService.obtenerSuscripcion(id);
        int asistencias = asistenciaRepositorio.contarPorEstudiante(id);
        int turnos = horarioRepositorio.contarPorEstudiante(id);
        String[] partes = new String[3];
        int n = 0;
        if (s != null) {
            partes[n++] = "una suscripción " + s.getEstado();
        }
        if (asistencias > 0) {
            partes[n++] = asistencias + " asistencia(s)";
        }
        if (turnos > 0) {
            partes[n++] = turnos + " turno(s) en su horario";
        }
        if (n == 0) {
            return "ningún registro asociado";
        }
        StringBuilder sb = new StringBuilder(partes[0]);
        for (int i = 1; i < n; i++) {
            sb.append(i == n - 1 ? " y " : ", ").append(partes[i]);
        }
        return sb.toString();
    }

    /**
     * Busca estudiantes cuyo "apellido nombre" empiece por el texto dado,
     * usando el arbol binario de busqueda. Devuelve los resultados ya ordenados.
     */
    public Estudiante[] buscarPorNombre(String texto) {
        return indicePorNombre.buscarPorPrefijo(normalizar(texto));
    }

    /** Devuelve todos los estudiantes ordenados (recorrido en-orden del arbol). */
    public Estudiante[] listarTodos() {
        return indicePorNombre.enOrden();
    }

    /** Indice ABB por nombre (solo lectura), para dibujarlo y mostrar sus recorridos. */
    public ArbolBinarioBusqueda<Estudiante> indicePorNombre() {
        return indicePorNombre;
    }

    /** Clave de ordenamiento: "apellido nombre id", normalizada y unica por id. */
    private static String claveNombre(Estudiante e) {
        return normalizar(e.getApellido()) + " " + normalizar(e.getNombre()) + " " + e.getId();
    }

    /** Pasa a minusculas y quita tildes para que el orden/busqueda ignore acentos. */
    private static String normalizar(String texto) {
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase().trim();
    }

    private String generarNuevoId() {
        String ultimo = repositorio.obtenerUltimoId(); // ej: "EST007", o null si no hay
        if (ultimo == null) {
            return "EST001";
        }
        int numero = Integer.parseInt(ultimo.substring(3)) + 1;
        return String.format("EST%03d", numero);
    }
}
