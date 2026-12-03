package com.yaku.service;

import com.yaku.estructuras.ArbolProgramas;
import com.yaku.estructuras.NodoPrograma;
import com.yaku.model.Estudiante;
import com.yaku.model.Programa;
import com.yaku.repository.IEstudianteRepository;
import com.yaku.repository.IProgramaRepository;

import java.util.List;

/**
 * Programas y niveles de la academia sobre el {@link ArbolProgramas}.
 *
 * Al iniciar se lee la tabla {@code programas} (por id, asi cada padre llega
 * antes que sus hijos) y se CONSTRUYE el arbol enlazando cada fila con su
 * padre en el lado guardado (Base de datos → Objetos → Arbol). Si la tabla
 * esta vacia se siembra la estructura de Yaku. El arbol resuelve:
 * <ul>
 *   <li>filtrar alumnos por programa incluyendo subniveles (subarbol);</li>
 *   <li>"Reporte de estructura academica" (preorden indentado);</li>
 *   <li>"Conteo de alumnos por programa" (postorden: los hijos se suman al padre);</li>
 *   <li>"Listado de niveles" del combo de registro de alumnos (inorden).</li>
 * </ul>
 */
public class ProgramaService {

    /** Desenlaces de agregar o eliminar un nivel; el texto lo pone la vista. */
    public enum Resultado { HECHO, NO_EXISTE, LADO_OCUPADO, NOMBRE_REPETIDO, NO_ES_HOJA, ES_RAIZ, TIENE_ALUMNOS }

    private final IProgramaRepository repositorio;
    private final IEstudianteRepository estudiantes;
    private ArbolProgramas arbol;

    public ProgramaService(IProgramaRepository repositorio, IEstudianteRepository estudiantes) {
        this.repositorio = repositorio;
        this.estudiantes = estudiantes;
        if (repositorio.listarTodos().isEmpty()) {
            sembrarEstructuraYaku();
        }
        construir();
    }

    /** Persiste el arbol por defecto recorriendolo en PREORDEN (un padre antes que sus hijos). */
    private void sembrarEstructuraYaku() {
        ArbolProgramas base = ArbolProgramas.crearProgramasYaku();
        sembrar(base.getRaiz(), null, null);
    }

    private void sembrar(NodoPrograma n, Integer padreId, String lado) {
        if (n == null) {
            return;
        }
        int id = repositorio.guardar(n.getNombre(), padreId, lado);
        sembrar(n.getIzquierdo(), id, ArbolProgramas.Lado.IZQUIERDO.name());
        sembrar(n.getDerecho(), id, ArbolProgramas.Lado.DERECHO.name());
    }

    /** Reconstruye el arbol desde la tabla. O(n²) en el peor caso (cada insercion busca al padre). */
    public final void construir() {
        ArbolProgramas a = new ArbolProgramas();
        for (Programa p : repositorio.listarTodos()) {   // transporte JDBC → arbol
            if (p.padreId() == null) {
                a.insertarRaiz(p.id(), p.nombre());
            } else {
                a.insertar(p.padreId(), p.id(), p.nombre(), ArbolProgramas.Lado.valueOf(p.lado()));
            }
        }
        arbol = a;
    }

    public ArbolProgramas arbol() {
        return arbol;
    }

    /** Nombre del nivel (busqueda en el arbol), o "Sin nivel". */
    public String nombreNivel(Integer nivelId) {
        if (nivelId == null) {
            return "Sin nivel";
        }
        NodoPrograma n = arbol.buscarPorId(nivelId);
        return n == null ? "Sin nivel" : n.getNombre();
    }

    /** "Listado de niveles" para el combo de registro: recorrido INORDEN. */
    public NodoPrograma[] listadoDeNiveles() {
        return arbol.inorden();
    }

    /** Preorden indentado: un programa siempre aparece antes que sus subniveles. */
    public String[] reporteEstructura() {
        return arbol.reporteEstructura();
    }

    /**
     * Alumnos del programa {@code id} y de TODOS sus subniveles: se obtienen
     * los ids del subarbol y se recorre la lista de alumnos una vez marcando
     * los que pertenecen. Recibe los alumnos ya en orden (inorden del ABB).
     */
    public Estudiante[] filtrarPorPrograma(Estudiante[] alumnos, int id) {
        int[] ids = arbol.idsDelSubarbol(id);
        int n = 0;
        boolean[] dentro = new boolean[alumnos.length];
        for (int i = 0; i < alumnos.length; i++) {
            Integer nivel = alumnos[i].getNivelId();
            for (int k = 0; nivel != null && k < ids.length && !dentro[i]; k++) {
                if (ids[k] == nivel) {
                    dentro[i] = true;
                    n++;
                }
            }
        }
        Estudiante[] r = new Estudiante[n];
        int j = 0;
        for (int i = 0; i < alumnos.length; i++) {
            if (dentro[i]) {
                r[j++] = alumnos[i];
            }
        }
        return r;
    }

    /** "Conteo de alumnos por programa": recorrido POSTORDEN con los alumnos directos de cada nodo. */
    public ArbolProgramas.ConteoPrograma[] conteoPorPrograma() {
        return arbol.conteoPorPrograma(n -> estudiantes.contarPorNivel(n.getId()));
    }

    /**
     * Agrega un subnivel bajo {@code idPadre} en el lado indicado, si esta libre
     * y el nombre no se repite. Persiste y luego enlaza el nodo en el arbol.
     */
    public Resultado agregarSubnivel(int idPadre, String nombre, ArbolProgramas.Lado lado) {
        if (arbol.buscarPorId(idPadre) == null) {
            return Resultado.NO_EXISTE;
        }
        if (!arbol.ladoLibre(idPadre, lado)) {
            return Resultado.LADO_OCUPADO;
        }
        if (arbol.buscar(nombre) != null) {
            return Resultado.NOMBRE_REPETIDO;
        }
        int id = repositorio.guardar(nombre.trim(), idPadre, lado.name());
        arbol.insertar(idPadre, id, nombre, lado);
        return Resultado.HECHO;
    }

    /** Elimina un nivel HOJA que no tenga alumnos inscritos. */
    public Resultado eliminarNivel(int id) {
        NodoPrograma n = arbol.buscarPorId(id);
        if (n == null) {
            return Resultado.NO_EXISTE;
        }
        if (n == arbol.getRaiz()) {
            return Resultado.ES_RAIZ;
        }
        if (!n.esHoja()) {
            return Resultado.NO_ES_HOJA;
        }
        if (estudiantes.contarPorNivel(id) > 0) {
            return Resultado.TIENE_ALUMNOS;
        }
        repositorio.eliminar(id);
        arbol.eliminarHoja(id);
        return Resultado.HECHO;
    }

    /** Cuantos programas hay guardados (para el seed y pruebas). */
    public int cantidad() {
        List<Programa> todos = repositorio.listarTodos();
        return todos.size();
    }
}
