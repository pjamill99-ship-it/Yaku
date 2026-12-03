package com.yaku.estructuras;

import com.yaku.model.Suscripcion;

/**
 * ARBOL AVL (arbol binario de busqueda auto-balanceado) indexado por el id de
 * la suscripcion (clave {@code int}) y con la {@link Suscripcion} como valor.
 *
 * <h2>Invariante AVL</h2>
 * Para todo nodo, el FACTOR DE EQUILIBRIO
 * {@code FE = altura(izquierdo) − altura(derecho)} vale −1, 0 o +1. Con ello la
 * altura es siempre O(log n) y buscar, insertar y eliminar cuestan O(log n)
 * incluso si las claves llegan ordenadas (en un ABB comun degenerarian en una
 * lista, O(n)). Convencion: altura(vacio) = 0, altura(hoja) = 1; cada nodo
 * guarda su altura para calcular el FE en O(1).
 *
 * <h2>Rebalanceo</h2>
 * Tras insertar o eliminar, en el camino de vuelta hacia la raiz se actualiza
 * la altura de cada nodo y, si su FE sale de [−1, +1], se aplica una rotacion:
 * <pre>
 *  FE = +2 y FE(izq) ≥ 0  → caso LL → rotacion simple DERECHA
 *  FE = +2 y FE(izq) < 0  → caso LR → rotacion doble IZQUIERDA-DERECHA
 *                            (izquierda en el hijo izq. y derecha en el nodo)
 *  FE = −2 y FE(der) ≤ 0  → caso RR → rotacion simple IZQUIERDA
 *  FE = −2 y FE(der) > 0  → caso RL → rotacion doble DERECHA-IZQUIERDA
 *                            (derecha en el hijo der. y izquierda en el nodo)
 * </pre>
 * Cada rotacion aplicada queda en un registro propio (lista enlazada de
 * textos) que se consulta con {@link #logRotaciones()}, por ejemplo
 * "Rotación simple derecha en nodo 30".
 *
 * <p>En Yaku, {@code SuscripcionService} carga este arbol al iniciar, lo
 * sincroniza al crear, abonar, consumir o cancelar y resuelve
 * {@code buscarPorId} con el. La pestana Estructuras incluye una demo
 * interactiva.</p>
 */
public class ArbolAVLSuscripciones {

    /** Nodo AVL: clave, valor, altura del subarbol y enlaces a los hijos. */
    private static final class Nodo {
        int clave;
        Suscripcion valor;
        int altura = 1;
        Nodo izquierdo;
        Nodo derecho;

        Nodo(int clave, Suscripcion valor) {
            this.clave = clave;
            this.valor = valor;
        }
    }

    /** Nodo del registro (log) de rotaciones: lista enlazada simple de textos. */
    private static final class NodoLog {
        final String texto;
        NodoLog siguiente;

        NodoLog(String texto) {
            this.texto = texto;
        }
    }

    private Nodo raiz;
    private int tamanio;
    private NodoLog logInicio;
    private NodoLog logFin;
    private int logTamanio;

    // ---- Consultas basicas -------------------------------------------------

    public int tamanio() {
        return tamanio;
    }

    public boolean estaVacio() {
        return raiz == null;
    }

    /** Altura del arbol (0 si esta vacio). O(1): se lee de la raiz. */
    public int altura() {
        return altura(raiz);
    }

    private static int altura(Nodo n) {
        return n == null ? 0 : n.altura;
    }

    private static void actualizarAltura(Nodo n) {
        n.altura = 1 + Math.max(altura(n.izquierdo), altura(n.derecho));
    }

    /** FE = h(izquierdo) − h(derecho) del nodo. */
    private static int factorEquilibrio(Nodo n) {
        return n == null ? 0 : altura(n.izquierdo) - altura(n.derecho);
    }

    /**
     * Factor de equilibrio del nodo con esa clave.
     * @throws IllegalArgumentException si la clave no existe.
     */
    public int factorEquilibrio(int clave) {
        Nodo n = buscarNodo(clave);
        if (n == null) {
            throw new IllegalArgumentException("No existe la clave " + clave);
        }
        return factorEquilibrio(n);
    }

    // ---- Busqueda ----------------------------------------------------------

    /**
     * Busqueda binaria iterativa: si la clave es menor se baja a la izquierda,
     * si es mayor a la derecha. O(log n) por estar balanceado.
     * @return la suscripcion, o null si no existe.
     */
    public Suscripcion buscar(int clave) {
        Nodo n = buscarNodo(clave);
        return n == null ? null : n.valor;
    }

    /** @return true si la clave esta en el arbol. */
    public boolean contiene(int clave) {
        return buscarNodo(clave) != null;
    }

    private Nodo buscarNodo(int clave) {
        Nodo n = raiz;
        while (n != null) {
            if (clave < n.clave) {
                n = n.izquierdo;
            } else if (clave > n.clave) {
                n = n.derecho;
            } else {
                return n;
            }
        }
        return null;
    }

    // ---- Insercion ---------------------------------------------------------

    /**
     * Inserta (o reemplaza el valor de) la clave y rebalancea. O(log n).
     *
     * Algoritmo: insercion recursiva de ABB; al volver de la recursion se
     * llama a {@link #balancear} en cada nodo del camino, que actualiza su
     * altura y rota si |FE| = 2. Si la clave ya existia solo se actualiza el
     * valor (la forma del arbol no cambia).
     */
    public void insertar(int clave, Suscripcion valor) {
        raiz = insertar(raiz, clave, valor);
    }

    private Nodo insertar(Nodo n, int clave, Suscripcion valor) {
        if (n == null) {
            tamanio++;
            return new Nodo(clave, valor);
        }
        if (clave < n.clave) {
            n.izquierdo = insertar(n.izquierdo, clave, valor);
        } else if (clave > n.clave) {
            n.derecho = insertar(n.derecho, clave, valor);
        } else {
            n.valor = valor;
            return n;
        }
        return balancear(n);
    }

    // ---- Eliminacion -------------------------------------------------------

    /**
     * Elimina la clave y rebalancea. O(log n).
     *
     * Algoritmo: eliminacion de ABB (0 o 1 hijo: se reemplaza por el hijo;
     * 2 hijos: se copia el sucesor inorden —minimo del subarbol derecho— y se
     * elimina ese sucesor del subarbol derecho). En el camino de vuelta se
     * rebalancea cada nodo; a diferencia de la insercion, una eliminacion puede
     * requerir rotaciones en varios niveles.
     *
     * @return true si la clave existia.
     */
    public boolean eliminar(int clave) {
        boolean[] encontrado = new boolean[1];
        raiz = eliminar(raiz, clave, encontrado);
        if (encontrado[0]) {
            tamanio--;
        }
        return encontrado[0];
    }

    private Nodo eliminar(Nodo n, int clave, boolean[] encontrado) {
        if (n == null) {
            return null;
        }
        if (clave < n.clave) {
            n.izquierdo = eliminar(n.izquierdo, clave, encontrado);
        } else if (clave > n.clave) {
            n.derecho = eliminar(n.derecho, clave, encontrado);
        } else {
            encontrado[0] = true;
            if (n.izquierdo == null) {
                return n.derecho;
            }
            if (n.derecho == null) {
                return n.izquierdo;
            }
            Nodo sucesor = n.derecho;
            while (sucesor.izquierdo != null) {
                sucesor = sucesor.izquierdo;
            }
            n.clave = sucesor.clave;
            n.valor = sucesor.valor;
            n.derecho = eliminar(n.derecho, sucesor.clave, encontrado);
        }
        return balancear(n);
    }

    /** Vacia el arbol (el registro de rotaciones se conserva). */
    public void limpiar() {
        raiz = null;
        tamanio = 0;
    }

    // ---- Rebalanceo y rotaciones -------------------------------------------

    /**
     * Actualiza la altura de {@code n} y, si su FE es +2 o −2, aplica la
     * rotacion que corresponde al caso (LL, LR, RR o RL) y la registra.
     * @return la nueva raiz de este subarbol.
     */
    private Nodo balancear(Nodo n) {
        actualizarAltura(n);
        int fe = factorEquilibrio(n);
        if (fe > 1) {
            if (factorEquilibrio(n.izquierdo) >= 0) {
                registrar("Rotación simple derecha en nodo " + n.clave);
                return rotarDerecha(n);
            }
            registrar("Rotación doble izquierda-derecha en nodo " + n.clave
                    + " (izquierda en " + n.izquierdo.clave + ", derecha en " + n.clave + ")");
            return rotarIzquierdaDerecha(n);
        }
        if (fe < -1) {
            if (factorEquilibrio(n.derecho) <= 0) {
                registrar("Rotación simple izquierda en nodo " + n.clave);
                return rotarIzquierda(n);
            }
            registrar("Rotación doble derecha-izquierda en nodo " + n.clave
                    + " (derecha en " + n.derecho.clave + ", izquierda en " + n.clave + ")");
            return rotarDerechaIzquierda(n);
        }
        return n;
    }

    /**
     * Rotacion simple a la DERECHA sobre {@code y} (caso LL):
     * <pre>
     *        y                x
     *       / \             /   \
     *      x   C    ──▶    A     y
     *     / \                   / \
     *    A   B                 B   C
     * </pre>
     * {@code x} sube a la raiz del subarbol, {@code y} pasa a ser su hijo
     * derecho y el subarbol B cambia de padre. Se recalculan las alturas de
     * y (primero, porque ahora esta abajo) y de x. O(1).
     */
    private Nodo rotarDerecha(Nodo y) {
        Nodo x = y.izquierdo;
        Nodo b = x.derecho;
        x.derecho = y;
        y.izquierdo = b;
        actualizarAltura(y);
        actualizarAltura(x);
        return x;
    }

    /**
     * Rotacion simple a la IZQUIERDA sobre {@code x} (caso RR), simetrica a
     * {@link #rotarDerecha}:
     * <pre>
     *     x                    y
     *    / \                 /   \
     *   A   y      ──▶      x     C
     *      / \             / \
     *     B   C           A   B
     * </pre>
     * O(1).
     */
    private Nodo rotarIzquierda(Nodo x) {
        Nodo y = x.derecho;
        Nodo b = y.izquierdo;
        y.izquierdo = x;
        x.derecho = b;
        actualizarAltura(x);
        actualizarAltura(y);
        return y;
    }

    /**
     * Rotacion doble IZQUIERDA-DERECHA (caso LR: el hijo izquierdo esta cargado
     * a la derecha): primero rotacion izquierda en el hijo izquierdo, que lo
     * convierte en un caso LL, y luego rotacion derecha en el nodo. O(1).
     */
    private Nodo rotarIzquierdaDerecha(Nodo n) {
        n.izquierdo = rotarIzquierda(n.izquierdo);
        return rotarDerecha(n);
    }

    /**
     * Rotacion doble DERECHA-IZQUIERDA (caso RL: el hijo derecho esta cargado a
     * la izquierda): primero rotacion derecha en el hijo derecho (queda un caso
     * RR) y luego rotacion izquierda en el nodo. O(1).
     */
    private Nodo rotarDerechaIzquierda(Nodo n) {
        n.derecho = rotarDerecha(n.derecho);
        return rotarIzquierda(n);
    }

    // ---- Registro de rotaciones (lista enlazada propia) --------------------

    private void registrar(String texto) {
        NodoLog nuevo = new NodoLog(texto);
        if (logInicio == null) {
            logInicio = nuevo;
        } else {
            logFin.siguiente = nuevo;
        }
        logFin = nuevo;
        logTamanio++;
    }

    /** Rotaciones aplicadas, de la mas antigua a la mas reciente. */
    public String[] logRotaciones() {
        String[] r = new String[logTamanio];
        int i = 0;
        for (NodoLog n = logInicio; n != null; n = n.siguiente) {
            r[i++] = n.texto;
        }
        return r;
    }

    /** Borra el registro de rotaciones. */
    public void limpiarLog() {
        logInicio = null;
        logFin = null;
        logTamanio = 0;
    }

    // ---- Recorridos --------------------------------------------------------

    /** Claves en INORDEN (izq, raiz, der): salen ordenadas ascendentemente. O(n). */
    public int[] inorden() {
        int[] r = new int[tamanio];
        inorden(raiz, r, new int[1]);
        return r;
    }

    private void inorden(Nodo n, int[] r, int[] i) {
        if (n == null) {
            return;
        }
        inorden(n.izquierdo, r, i);
        r[i[0]++] = n.clave;
        inorden(n.derecho, r, i);
    }

    /** Claves en PREORDEN (raiz, izq, der). O(n). */
    public int[] preorden() {
        int[] r = new int[tamanio];
        preorden(raiz, r, new int[1]);
        return r;
    }

    private void preorden(Nodo n, int[] r, int[] i) {
        if (n == null) {
            return;
        }
        r[i[0]++] = n.clave;
        preorden(n.izquierdo, r, i);
        preorden(n.derecho, r, i);
    }

    /** Claves en POSTORDEN (izq, der, raiz). O(n). */
    public int[] postorden() {
        int[] r = new int[tamanio];
        postorden(raiz, r, new int[1]);
        return r;
    }

    private void postorden(Nodo n, int[] r, int[] i) {
        if (n == null) {
            return;
        }
        postorden(n.izquierdo, r, i);
        postorden(n.derecho, r, i);
        r[i[0]++] = n.clave;
    }

    /** Valores (suscripciones) en inorden, es decir, ordenados por id. O(n). */
    public Suscripcion[] valoresEnOrden() {
        Suscripcion[] r = new Suscripcion[tamanio];
        valoresEnOrden(raiz, r, new int[1]);
        return r;
    }

    private void valoresEnOrden(Nodo n, Suscripcion[] r, int[] i) {
        if (n == null) {
            return;
        }
        valoresEnOrden(n.izquierdo, r, i);
        r[i[0]++] = n.valor;
        valoresEnOrden(n.derecho, r, i);
    }

    // ---- Verificacion y dibujo ---------------------------------------------

    /**
     * Comprueba el invariante completo: orden de ABB, alturas almacenadas
     * correctas y |FE| ≤ 1 en todos los nodos. O(n). Se usa en las pruebas.
     */
    public boolean estaBalanceado() {
        return verificar(raiz, Long.MIN_VALUE, Long.MAX_VALUE) >= 0;
    }

    /** @return la altura real del subarbol, o −1 si viola alguna propiedad. */
    private int verificar(Nodo n, long min, long max) {
        if (n == null) {
            return 0;
        }
        if (n.clave <= min || n.clave >= max) {
            return -1;
        }
        int hi = verificar(n.izquierdo, min, n.clave);
        int hd = verificar(n.derecho, n.clave, max);
        if (hi < 0 || hd < 0 || Math.abs(hi - hd) > 1 || n.altura != 1 + Math.max(hi, hd)) {
            return -1;
        }
        return n.altura;
    }

    /**
     * Posiciones para dibujar el arbol (ver {@link PosicionNodo}); el detalle de
     * cada nodo es su factor de equilibrio, p. ej. "FE=+1". O(n).
     */
    public PosicionNodo[] dibujar() {
        PosicionNodo[] salida = new PosicionNodo[tamanio];
        ubicar(raiz, 0, -1, salida, new int[1], new int[1]);
        return salida;
    }

    private void ubicar(Nodo n, int nivel, int padre, PosicionNodo[] salida, int[] indice, int[] columna) {
        if (n == null) {
            return;
        }
        int mio = indice[0]++;
        ubicar(n.izquierdo, nivel + 1, mio, salida, indice, columna);
        int fe = factorEquilibrio(n);
        String detalle = "FE=" + (fe > 0 ? "+" : "") + fe + (Math.abs(fe) > 1 ? "!" : "");
        salida[mio] = new PosicionNodo(String.valueOf(n.clave), detalle, columna[0]++, nivel, padre);
        ubicar(n.derecho, nivel + 1, mio, salida, indice, columna);
    }
}
