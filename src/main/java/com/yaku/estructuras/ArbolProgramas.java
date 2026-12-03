package com.yaku.estructuras;

import java.util.function.ToIntFunction;

/**
 * ARBOL BINARIO (no de busqueda) con la jerarquia de programas y niveles de
 * la academia. Cada {@link NodoPrograma} tiene como maximo dos hijos; la
 * posicion (izquierdo/derecho) la decide quien inserta, no un orden de claves.
 *
 * <p>Estructura de Yaku ({@link #crearProgramasYaku()}):</p>
 * <pre>
 *                      Programa General
 *                 ┌───────────┴───────────┐
 *             Formativo                 Adultos
 *          ┌──────┴────────┐         ┌─────┴─────┐
 *     Iniciación  Perfeccionamiento Aprendizaje Avanzado
 *      ┌───┴────┐
 *   Básico  Intermedio
 * </pre>
 *
 * <p>Por que un arbol binario: la oferta academica es JERARQUICA (programa →
 * subprograma → nivel) y cada programa se divide en a lo sumo dos ramas. Un
 * alumno inscrito en un nivel pertenece tambien a todos sus ancestros, asi que
 * "los alumnos de Formativo" son los de su SUBARBOL completo; los recorridos
 * resuelven los reportes:</p>
 * <ul>
 *   <li>PREORDEN (raiz, izq, der): el padre sale antes que sus hijos →
 *       "Reporte de estructura academica" indentado ({@link #reporteEstructura}).</li>
 *   <li>POSTORDEN (izq, der, raiz): los hijos se procesan antes que el padre →
 *       "Conteo de alumnos por programa": cada programa suma lo de sus
 *       subniveles ya contados ({@link #conteoPorPrograma}).</li>
 *   <li>INORDEN (izq, raiz, der): listado de niveles para el combo de
 *       niveles del registro de alumnos.</li>
 * </ul>
 *
 * <p>Los ids y nombres son unicos. Convencion de altura: arbol vacio = 0, una
 * hoja = 1. Complejidad (n = nodos): buscar O(n) (no hay orden que permita
 * descartar ramas); insertar O(n) (busca al padre); eliminar una hoja O(n);
 * altura y recorridos O(n).</p>
 */
public class ArbolProgramas {

    /** Lado en el que se cuelga un hijo. */
    public enum Lado { IZQUIERDO, DERECHO }

    /**
     * Fila del conteo por programa: el nodo, su profundidad, los alumnos
     * inscritos directamente en el y el total de su subarbol.
     */
    public record ConteoPrograma(NodoPrograma nodo, int profundidad, int directos, int total) {}

    private NodoPrograma raiz;
    private int tamanio;

    /** Arbol de programas y niveles de la academia Yaku (ids 1..9). */
    public static ArbolProgramas crearProgramasYaku() {
        ArbolProgramas a = new ArbolProgramas();
        a.insertarRaiz(1, "Programa General");
        a.insertar(1, 2, "Formativo", Lado.IZQUIERDO);
        a.insertar(1, 3, "Adultos", Lado.DERECHO);
        a.insertar(2, 4, "Iniciación", Lado.IZQUIERDO);
        a.insertar(2, 5, "Perfeccionamiento", Lado.DERECHO);
        a.insertar(4, 6, "Básico", Lado.IZQUIERDO);
        a.insertar(4, 7, "Intermedio", Lado.DERECHO);
        a.insertar(3, 8, "Aprendizaje", Lado.IZQUIERDO);
        a.insertar(3, 9, "Avanzado", Lado.DERECHO);
        return a;
    }

    public NodoPrograma getRaiz() {
        return raiz;
    }

    public int tamanio() {
        return tamanio;
    }

    public boolean estaVacio() {
        return raiz == null;
    }

    // ---- Insercion ---------------------------------------------------------

    /**
     * Crea la raiz del arbol.
     * @return false si el arbol ya tenia raiz.
     */
    public boolean insertarRaiz(int id, String nombre) {
        if (raiz != null) {
            return false;
        }
        raiz = new NodoPrograma(id, validarNombre(nombre));
        tamanio = 1;
        return true;
    }

    /**
     * Cuelga un nodo nuevo del nodo {@code idPadre}, en el lado indicado.
     * Algoritmo: se busca el padre (preorden, O(n)) y se enlaza el hijo en el
     * puntero {@code izquierdo} o {@code derecho} si esta libre.
     *
     * @return true si se inserto; false si el padre no existe, ese lado ya esta
     *         ocupado (un nodo binario admite solo dos hijos) o ya hay un nodo
     *         con ese id o ese nombre.
     */
    public boolean insertar(int idPadre, int id, String nombre, Lado lado) {
        String n = validarNombre(nombre);
        if (buscarPorId(id) != null || buscar(n) != null) {
            return false;
        }
        NodoPrograma p = buscarPorId(idPadre);
        if (p == null) {
            return false;
        }
        if (lado == Lado.IZQUIERDO) {
            if (p.izquierdo != null) {
                return false;
            }
            p.izquierdo = new NodoPrograma(id, n);
        } else {
            if (p.derecho != null) {
                return false;
            }
            p.derecho = new NodoPrograma(id, n);
        }
        tamanio++;
        return true;
    }

    /** true si el lado indicado del nodo esta libre (y el nodo existe). */
    public boolean ladoLibre(int idPadre, Lado lado) {
        NodoPrograma p = buscarPorId(idPadre);
        return p != null && (lado == Lado.IZQUIERDO ? p.izquierdo == null : p.derecho == null);
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del programa es obligatorio");
        }
        return nombre.trim();
    }

    // ---- Busqueda ----------------------------------------------------------

    /**
     * Busqueda por nombre (ignora mayusculas) recorriendo en PREORDEN: se
     * compara la raiz; si no coincide se busca en el subarbol izquierdo y, si
     * tampoco, en el derecho. O(n).
     */
    public NodoPrograma buscar(String nombre) {
        return nombre == null ? null : buscar(raiz, nombre.trim());
    }

    private NodoPrograma buscar(NodoPrograma n, String nombre) {
        if (n == null) {
            return null;
        }
        if (n.getNombre().equalsIgnoreCase(nombre)) {
            return n;
        }
        NodoPrograma enIzq = buscar(n.izquierdo, nombre);
        return enIzq != null ? enIzq : buscar(n.derecho, nombre);
    }

    /** Busqueda por id, en preorden. O(n). @return el nodo o null. */
    public NodoPrograma buscarPorId(int id) {
        return buscarPorId(raiz, id);
    }

    private NodoPrograma buscarPorId(NodoPrograma n, int id) {
        if (n == null) {
            return null;
        }
        if (n.getId() == id) {
            return n;
        }
        NodoPrograma enIzq = buscarPorId(n.izquierdo, id);
        return enIzq != null ? enIzq : buscarPorId(n.derecho, id);
    }

    /**
     * Ids del nodo {@code id} y de todo su subarbol: se BUSCA el nodo y luego
     * se RECORRE su subarbol en preorden. Sirve para filtrar los alumnos de un
     * programa incluyendo sus subniveles. O(n).
     * @return arreglo vacio si el id no existe.
     */
    public int[] idsDelSubarbol(int id) {
        NodoPrograma inicio = buscarPorId(id);
        int[] r = new int[contar(inicio)];
        recolectarIds(inicio, r, new int[1]);
        return r;
    }

    private void recolectarIds(NodoPrograma n, int[] r, int[] i) {
        if (n == null) {
            return;
        }
        r[i[0]++] = n.getId();
        recolectarIds(n.izquierdo, r, i);
        recolectarIds(n.derecho, r, i);
    }

    // ---- Eliminacion -------------------------------------------------------

    /**
     * Elimina un NIVEL HOJA (sin subniveles). Se busca al padre recorriendo el
     * arbol y se pone en null el enlace que apunta a la hoja. La raiz no se
     * elimina. O(n).
     * @return true si se elimino; false si no existe, no es hoja o es la raiz.
     */
    public boolean eliminarHoja(int id) {
        if (raiz == null || raiz.getId() == id) {
            return false;
        }
        NodoPrograma padre = buscarPadre(raiz, id);
        if (padre == null) {
            return false;
        }
        if (padre.izquierdo != null && padre.izquierdo.getId() == id) {
            if (!padre.izquierdo.esHoja()) {
                return false;
            }
            padre.izquierdo = null;
        } else {
            if (!padre.derecho.esHoja()) {
                return false;
            }
            padre.derecho = null;
        }
        tamanio--;
        return true;
    }

    private NodoPrograma buscarPadre(NodoPrograma n, int idHijo) {
        if (n == null) {
            return null;
        }
        if ((n.izquierdo != null && n.izquierdo.getId() == idHijo)
                || (n.derecho != null && n.derecho.getId() == idHijo)) {
            return n;
        }
        NodoPrograma enIzq = buscarPadre(n.izquierdo, idHijo);
        return enIzq != null ? enIzq : buscarPadre(n.derecho, idHijo);
    }

    private int contar(NodoPrograma n) {
        return n == null ? 0 : 1 + contar(n.izquierdo) + contar(n.derecho);
    }

    // ---- Altura ------------------------------------------------------------

    /** altura(vacio) = 0; altura(n) = 1 + max(altura(izq), altura(der)). O(n). */
    public int altura() {
        return altura(raiz);
    }

    private int altura(NodoPrograma n) {
        return n == null ? 0 : 1 + Math.max(altura(n.izquierdo), altura(n.derecho));
    }

    // ---- Recorridos (devuelven arreglos propios) ---------------------------

    /** PREORDEN: raiz → izquierdo → derecho. O(n). */
    public NodoPrograma[] preorden() {
        NodoPrograma[] r = new NodoPrograma[tamanio];
        preorden(raiz, r, new int[1]);
        return r;
    }

    private void preorden(NodoPrograma n, NodoPrograma[] r, int[] i) {
        if (n == null) {
            return;
        }
        r[i[0]++] = n;
        preorden(n.izquierdo, r, i);
        preorden(n.derecho, r, i);
    }

    /** INORDEN: izquierdo → raiz → derecho. O(n). */
    public NodoPrograma[] inorden() {
        NodoPrograma[] r = new NodoPrograma[tamanio];
        inorden(raiz, r, new int[1]);
        return r;
    }

    private void inorden(NodoPrograma n, NodoPrograma[] r, int[] i) {
        if (n == null) {
            return;
        }
        inorden(n.izquierdo, r, i);
        r[i[0]++] = n;
        inorden(n.derecho, r, i);
    }

    /** POSTORDEN: izquierdo → derecho → raiz. O(n). */
    public NodoPrograma[] postorden() {
        NodoPrograma[] r = new NodoPrograma[tamanio];
        postorden(raiz, r, new int[1]);
        return r;
    }

    private void postorden(NodoPrograma n, NodoPrograma[] r, int[] i) {
        if (n == null) {
            return;
        }
        postorden(n.izquierdo, r, i);
        postorden(n.derecho, r, i);
        r[i[0]++] = n;
    }

    // ---- Reportes basados en recorridos ------------------------------------

    /**
     * "Reporte de estructura academica": recorrido en PREORDEN llevando la
     * profundidad; cada linea se indenta segun su nivel, de modo que todo
     * programa aparece antes que sus subniveles. O(n).
     */
    public String[] reporteEstructura() {
        String[] lineas = new String[tamanio];
        reporte(raiz, 0, "", lineas, new int[1]);
        return lineas;
    }

    private void reporte(NodoPrograma n, int profundidad, String lado, String[] lineas, int[] i) {
        if (n == null) {
            return;
        }
        lineas[i[0]++] = "    ".repeat(profundidad) + (profundidad == 0 ? "" : "└─ ") + n.getNombre() + lado;
        reporte(n.izquierdo, profundidad + 1, "  (izq.)", lineas, i);
        reporte(n.derecho, profundidad + 1, "  (der.)", lineas, i);
    }

    /**
     * "Conteo de alumnos por programa": recorrido en POSTORDEN. La llamada
     * recursiva devuelve el total de cada subarbol; como los hijos se procesan
     * ANTES que el padre, el total del padre es
     * {@code directos(padre) + total(izq) + total(der)} sin volver a recorrer
     * a los hijos. Las filas quedan en orden postorden. O(n) llamadas a
     * {@code directos}.
     *
     * @param directos alumnos inscritos directamente en cada nodo.
     */
    public ConteoPrograma[] conteoPorPrograma(ToIntFunction<NodoPrograma> directos) {
        ConteoPrograma[] filas = new ConteoPrograma[tamanio];
        contarPostorden(raiz, 0, directos, filas, new int[1]);
        return filas;
    }

    private int contarPostorden(NodoPrograma n, int profundidad, ToIntFunction<NodoPrograma> directos,
                                ConteoPrograma[] filas, int[] i) {
        if (n == null) {
            return 0;
        }
        int izq = contarPostorden(n.izquierdo, profundidad + 1, directos, filas, i);
        int der = contarPostorden(n.derecho, profundidad + 1, directos, filas, i);
        int propios = directos.applyAsInt(n);
        int total = propios + izq + der;
        filas[i[0]++] = new ConteoPrograma(n, profundidad, propios, total);
        return total;
    }
}
