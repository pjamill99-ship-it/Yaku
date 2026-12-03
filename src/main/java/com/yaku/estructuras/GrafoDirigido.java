package com.yaku.estructuras;

import java.util.function.IntFunction;

/**
 * GRAFO DIRIGIDO generico representado con LISTAS DE ADYACENCIA hechas con
 * nodos propios (sin {@code Map}, {@code Set} ni {@code List}).
 *
 * <pre>
 *  vertices:  [ACTIVA]──▶[AGOTADA]──▶[CANCELADA]──▶null      (lista de vertices)
 *                │            │             │
 *   aristas:  AGOTADA      ACTIVA         ACTIVA              (lista de adyacencia
 *             CANCELADA    CANCELADA                           de cada vertice)
 * </pre>
 *
 * <ul>
 *   <li>Los vertices forman una lista enlazada en orden de insercion; cada uno
 *       recibe un indice 0..V-1 que se usa para marcar visitados en el BFS.</li>
 *   <li>Cada vertice tiene su propia lista enlazada de aristas salientes
 *       (cada arista apunta al nodo del vertice destino).</li>
 * </ul>
 *
 * <p>Complejidad (V = vertices, E = aristas): buscar un vertice O(V);
 * agregarArista / existeArista O(V + grado); adyacentes O(V + grado);
 * BFS {@link #alcanzablesDesde} O(V + E) usando la cola propia
 * {@link ColaRecepcion}.</p>
 *
 * <p>En Yaku es el grafo de transiciones de {@code MaquinaEstadosSuscripcion}:
 * {@code SuscripcionService} valida contra el cada cambio de estado (abonar,
 * consumir la ultima clase, cancelar, anular una asistencia) con
 * {@link #existeArista}, y la pantalla Suscripciones habilita "Cancelar" solo
 * si existe la arista hacia CANCELADA. Un grafo sirve porque las reglas son
 * pares (origen, destino) dirigidos: CANCELADA → ACTIVA esta permitido, pero
 * CANCELADA → AGOTADA no.</p>
 *
 * @param <T> tipo de los vertices (se comparan con {@code equals}).
 */
public class GrafoDirigido<T> {

    /** Vertice: su valor, su indice, su lista de aristas y el siguiente vertice. */
    private static final class NodoVertice<T> {
        final T valor;
        final int indice;
        NodoArista<T> primeraArista;
        NodoArista<T> ultimaArista;
        int grado;
        NodoVertice<T> siguiente;

        NodoVertice(T valor, int indice) {
            this.valor = valor;
            this.indice = indice;
        }
    }

    /** Arista saliente: referencia al vertice destino y a la siguiente arista. */
    private static final class NodoArista<T> {
        final NodoVertice<T> destino;
        NodoArista<T> siguiente;

        NodoArista(NodoVertice<T> destino) {
            this.destino = destino;
        }
    }

    private final IntFunction<T[]> fabrica;
    private NodoVertice<T> primerVertice;
    private NodoVertice<T> ultimoVertice;
    private int cantidadVertices;
    private int cantidadAristas;

    /**
     * @param fabrica crea arreglos del tipo de los vertices (p. ej.
     *                {@code EstadoSuscripcion[]::new}); se usa para devolver
     *                adyacentes, vertices y recorridos como arreglos propios.
     */
    public GrafoDirigido(IntFunction<T[]> fabrica) {
        this.fabrica = fabrica;
    }

    /** Busqueda secuencial del vertice en la lista de vertices. O(V). */
    private NodoVertice<T> buscar(T valor) {
        for (NodoVertice<T> v = primerVertice; v != null; v = v.siguiente) {
            if (v.valor.equals(valor)) {
                return v;
            }
        }
        return null;
    }

    /** Agrega un vertice aislado si aun no existe (al final de la lista). O(V). */
    public void agregarVertice(T vertice) {
        obtenerOCrear(vertice);
    }

    private NodoVertice<T> obtenerOCrear(T valor) {
        if (valor == null) {
            throw new IllegalArgumentException("El vertice no puede ser null");
        }
        NodoVertice<T> v = buscar(valor);
        if (v == null) {
            v = new NodoVertice<>(valor, cantidadVertices);
            if (primerVertice == null) {
                primerVertice = v;
            } else {
                ultimoVertice.siguiente = v;
            }
            ultimoVertice = v;
            cantidadVertices++;
        }
        return v;
    }

    /**
     * Agrega la arista dirigida origen → destino (crea los vertices si faltan).
     * Si la arista ya existe no se duplica. La arista se enlaza al final de la
     * lista de adyacencia del origen para conservar el orden de insercion.
     */
    public void agregarArista(T origen, T destino) {
        NodoVertice<T> o = obtenerOCrear(origen);
        NodoVertice<T> d = obtenerOCrear(destino);
        for (NodoArista<T> a = o.primeraArista; a != null; a = a.siguiente) {
            if (a.destino == d) {
                return;
            }
        }
        NodoArista<T> nueva = new NodoArista<>(d);
        if (o.primeraArista == null) {
            o.primeraArista = nueva;
        } else {
            o.ultimaArista.siguiente = nueva;
        }
        o.ultimaArista = nueva;
        o.grado++;
        cantidadAristas++;
    }

    /** @return true si existe la arista dirigida origen → destino. */
    public boolean existeArista(T origen, T destino) {
        NodoVertice<T> o = buscar(origen);
        if (o == null) {
            return false;
        }
        for (NodoArista<T> a = o.primeraArista; a != null; a = a.siguiente) {
            if (a.destino.valor.equals(destino)) {
                return true;
            }
        }
        return false;
    }

    /** Vertices destino directamente alcanzables desde {@code origen} (copia en arreglo). */
    public T[] adyacentes(T origen) {
        NodoVertice<T> o = buscar(origen);
        if (o == null) {
            return fabrica.apply(0);
        }
        T[] resultado = fabrica.apply(o.grado);
        int i = 0;
        for (NodoArista<T> a = o.primeraArista; a != null; a = a.siguiente) {
            resultado[i++] = a.destino.valor;
        }
        return resultado;
    }

    /** Todos los vertices, en orden de insercion (copia en arreglo). */
    public T[] vertices() {
        T[] resultado = fabrica.apply(cantidadVertices);
        int i = 0;
        for (NodoVertice<T> v = primerVertice; v != null; v = v.siguiente) {
            resultado[i++] = v.valor;
        }
        return resultado;
    }

    public int cantidadVertices() {
        return cantidadVertices;
    }

    public int cantidadAristas() {
        return cantidadAristas;
    }

    /**
     * Recorrido en ANCHURA (BFS) desde {@code origen}. Devuelve los vertices
     * alcanzables (sin incluir el propio origen) en el orden en que se visitan.
     *
     * Algoritmo: se marca el origen y se encola. Mientras la cola no este
     * vacia se desencola un vertice y se recorre su lista de adyacencia; cada
     * vecino no marcado se marca, se agrega al resultado y se encola. Los
     * visitados se marcan en un {@code boolean[]} indexado por el indice del
     * vertice (O(1) por consulta). O(V + E).
     */
    public T[] alcanzablesDesde(T origen) {
        NodoVertice<T> inicio = buscar(origen);
        if (inicio == null) {
            return fabrica.apply(0);
        }
        boolean[] marcado = new boolean[cantidadVertices];
        T[] visitados = fabrica.apply(cantidadVertices);
        int cantidad = 0;

        ColaRecepcion<NodoVertice<T>> cola = new ColaRecepcion<>();
        marcado[inicio.indice] = true;
        cola.enqueue(inicio);
        while (!cola.estaVacia()) {
            NodoVertice<T> actual = cola.dequeue();
            for (NodoArista<T> a = actual.primeraArista; a != null; a = a.siguiente) {
                NodoVertice<T> vecino = a.destino;
                if (!marcado[vecino.indice]) {
                    marcado[vecino.indice] = true;
                    visitados[cantidad++] = vecino.valor;
                    cola.enqueue(vecino);
                }
            }
        }
        // Se recorta el arreglo al numero real de visitados (copia manual).
        T[] resultado = fabrica.apply(cantidad);
        for (int i = 0; i < cantidad; i++) {
            resultado[i] = visitados[i];
        }
        return resultado;
    }
}
