package com.yaku.estructuras;

/**
 * ARBOL BINARIO (no de busqueda) con la jerarquia de programas y niveles de
 * la academia. Cada {@link NodoPrograma} tiene como maximo dos hijos; la
 * posicion (izquierdo/derecho) la decide quien inserta, no un orden de claves.
 *
 * <p>Estructura de Yaku ({@link #crearProgramasYaku()}):</p>
 * <pre>
 *                         Programa General
 *                    ┌────────────┴────────────┐
 *                Formativo                   Adultos
 *            ┌───────┴────────┐          ┌──────┴──────┐
 *       Iniciación   Perfeccionamiento  Aprendizaje  Avanzado
 *        ┌───┴────┐       ┌───┴────┐
 *     Básico  Intermedio Técnica  Competencia
 * </pre>
 *
 * <p>Los nombres son unicos (se usan para ubicar al padre al insertar).
 * Convencion de altura: arbol vacio = 0, una hoja = 1 (se cuentan nodos en el
 * camino mas largo de la raiz a una hoja).</p>
 *
 * <p>Complejidad (n = nodos): {@link #buscar} O(n) porque no hay orden que
 * permita descartar ramas; {@link #insertar} O(n) (busca al padre);
 * {@link #eliminar} O(n); {@link #altura} y los recorridos O(n).</p>
 */
public class ArbolProgramas {

    /** Lado en el que se cuelga un hijo. */
    public enum Lado { IZQUIERDO, DERECHO }

    private NodoPrograma raiz;
    private int tamanio;

    /** Arbol vacio. */
    public ArbolProgramas() {
    }

    /** Arbol con la raiz indicada. */
    public ArbolProgramas(String nombreRaiz) {
        raiz = new NodoPrograma(nombreRaiz);
        tamanio = 1;
    }

    /** Arbol de programas y niveles de la academia Yaku. */
    public static ArbolProgramas crearProgramasYaku() {
        ArbolProgramas a = new ArbolProgramas("Programa General");
        a.insertar("Programa General", "Formativo", Lado.IZQUIERDO);
        a.insertar("Programa General", "Adultos", Lado.DERECHO);
        a.insertar("Formativo", "Iniciación", Lado.IZQUIERDO);
        a.insertar("Formativo", "Perfeccionamiento", Lado.DERECHO);
        a.insertar("Iniciación", "Básico", Lado.IZQUIERDO);
        a.insertar("Iniciación", "Intermedio", Lado.DERECHO);
        a.insertar("Perfeccionamiento", "Técnica", Lado.IZQUIERDO);
        a.insertar("Perfeccionamiento", "Competencia", Lado.DERECHO);
        a.insertar("Adultos", "Aprendizaje", Lado.IZQUIERDO);
        a.insertar("Adultos", "Avanzado", Lado.DERECHO);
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
     * Cuelga un nodo nuevo {@code hijo} del nodo {@code padre}, en el lado
     * indicado. Si el arbol esta vacio, el hijo pasa a ser la raiz (el padre se
     * ignora).
     *
     * @return true si se inserto; false si el padre no existe, ese lado ya esta
     *         ocupado (un nodo binario admite solo dos hijos) o ya hay un nodo
     *         con ese nombre.
     */
    public boolean insertar(String padre, String hijo, Lado lado) {
        if (hijo == null || hijo.isBlank()) {
            throw new IllegalArgumentException("El nombre del hijo es obligatorio");
        }
        if (raiz == null) {
            raiz = new NodoPrograma(hijo.trim());
            tamanio = 1;
            return true;
        }
        if (buscar(hijo) != null) {
            return false;
        }
        NodoPrograma p = buscar(padre);
        if (p == null) {
            return false;
        }
        if (lado == Lado.IZQUIERDO) {
            if (p.izquierdo != null) {
                return false;
            }
            p.izquierdo = new NodoPrograma(hijo.trim());
        } else {
            if (p.derecho != null) {
                return false;
            }
            p.derecho = new NodoPrograma(hijo.trim());
        }
        tamanio++;
        return true;
    }

    // ---- Busqueda ----------------------------------------------------------

    /**
     * Busqueda por nombre (ignora mayusculas) recorriendo en PREORDEN: se
     * compara la raiz; si no coincide se busca en el subarbol izquierdo y, si
     * tampoco, en el derecho. O(n).
     * @return el nodo, o null si no existe.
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

    // ---- Eliminacion -------------------------------------------------------

    /**
     * Elimina el nodo y todo su subarbol (en un arbol de programas, quitar un
     * programa quita tambien sus niveles). Se busca el nodo junto con su padre
     * y se corta el enlace del padre hacia el; si es la raiz, el arbol queda
     * vacio. O(n).
     *
     * @return cantidad de nodos eliminados (0 si no existia).
     */
    public int eliminar(String nombre) {
        if (raiz == null || nombre == null) {
            return 0;
        }
        if (raiz.getNombre().equalsIgnoreCase(nombre.trim())) {
            int quitados = tamanio;
            raiz = null;
            tamanio = 0;
            return quitados;
        }
        NodoPrograma padre = buscarPadre(raiz, nombre.trim());
        if (padre == null) {
            return 0;
        }
        NodoPrograma objetivo;
        if (padre.izquierdo != null && padre.izquierdo.getNombre().equalsIgnoreCase(nombre.trim())) {
            objetivo = padre.izquierdo;
            padre.izquierdo = null;
        } else {
            objetivo = padre.derecho;
            padre.derecho = null;
        }
        int quitados = contar(objetivo);
        tamanio -= quitados;
        return quitados;
    }

    private NodoPrograma buscarPadre(NodoPrograma n, String nombreHijo) {
        if (n == null) {
            return null;
        }
        if ((n.izquierdo != null && n.izquierdo.getNombre().equalsIgnoreCase(nombreHijo))
                || (n.derecho != null && n.derecho.getNombre().equalsIgnoreCase(nombreHijo))) {
            return n;
        }
        NodoPrograma enIzq = buscarPadre(n.izquierdo, nombreHijo);
        return enIzq != null ? enIzq : buscarPadre(n.derecho, nombreHijo);
    }

    private int contar(NodoPrograma n) {
        return n == null ? 0 : 1 + contar(n.izquierdo) + contar(n.derecho);
    }

    // ---- Altura ------------------------------------------------------------

    /**
     * Altura recursiva: altura(vacio) = 0;
     * altura(n) = 1 + max(altura(izq), altura(der)). O(n).
     */
    public int altura() {
        return altura(raiz);
    }

    private int altura(NodoPrograma n) {
        if (n == null) {
            return 0;
        }
        return 1 + Math.max(altura(n.izquierdo), altura(n.derecho));
    }

    // ---- Recorridos (devuelven arreglos propios) ---------------------------

    /** PREORDEN: raiz → izquierdo → derecho. O(n). */
    public String[] preorden() {
        String[] r = new String[tamanio];
        preorden(raiz, r, new int[1]);
        return r;
    }

    private void preorden(NodoPrograma n, String[] r, int[] i) {
        if (n == null) {
            return;
        }
        r[i[0]++] = n.getNombre();
        preorden(n.izquierdo, r, i);
        preorden(n.derecho, r, i);
    }

    /** INORDEN: izquierdo → raiz → derecho. O(n). */
    public String[] inorden() {
        String[] r = new String[tamanio];
        inorden(raiz, r, new int[1]);
        return r;
    }

    private void inorden(NodoPrograma n, String[] r, int[] i) {
        if (n == null) {
            return;
        }
        inorden(n.izquierdo, r, i);
        r[i[0]++] = n.getNombre();
        inorden(n.derecho, r, i);
    }

    /** POSTORDEN: izquierdo → derecho → raiz. O(n). */
    public String[] postorden() {
        String[] r = new String[tamanio];
        postorden(raiz, r, new int[1]);
        return r;
    }

    private void postorden(NodoPrograma n, String[] r, int[] i) {
        if (n == null) {
            return;
        }
        postorden(n.izquierdo, r, i);
        postorden(n.derecho, r, i);
        r[i[0]++] = n.getNombre();
    }

    // ---- Dibujo ------------------------------------------------------------

    /**
     * Calcula la posicion de cada nodo para dibujarlo (ver {@link PosicionNodo}):
     * el indice en el arreglo se asigna en preorden y la columna en inorden. O(n).
     */
    public PosicionNodo[] dibujar() {
        PosicionNodo[] salida = new PosicionNodo[tamanio];
        ubicar(raiz, 0, -1, salida, new int[1], new int[1]);
        return salida;
    }

    private void ubicar(NodoPrograma n, int nivel, int padre, PosicionNodo[] salida,
                        int[] indice, int[] columna) {
        if (n == null) {
            return;
        }
        int mio = indice[0]++;
        ubicar(n.izquierdo, nivel + 1, mio, salida, indice, columna);
        salida[mio] = new PosicionNodo(n.getNombre(), null, columna[0]++, nivel, padre);
        ubicar(n.derecho, nivel + 1, mio, salida, indice, columna);
    }
}
