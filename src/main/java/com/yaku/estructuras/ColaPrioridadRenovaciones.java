package com.yaku.estructuras;

import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Suscripcion;

/**
 * COLA DE PRIORIDAD de suscripciones por renovar, implementada como un
 * MONTICULO BINARIO DE MINIMOS (min-heap) sobre un arreglo propio.
 *
 * <p>Prioridad: atiende primero la suscripcion con MENOS clases restantes
 * (la mas urgente de renovar); a igual saldo, la AGOTADA antes que la ACTIVA
 * (el alumno agotado ya no puede entrar a clase); si persiste el empate, la de
 * menor id (la mas antigua).</p>
 *
 * <p>Por que una cola de prioridad: la recepcion no atiende las renovaciones
 * por orden de llegada sino por urgencia, y cada vez solo necesita "la mas
 * urgente" (el frente). El monticulo entrega ese minimo en O(1) y lo retira en
 * O(log n), sin ordenar toda la coleccion.</p>
 *
 * <p>Representacion del arbol en el arreglo {@code heap[0..tamanio-1]}:</p>
 * <pre>
 *   padre(i) = (i - 1) / 2     hijoIzq(i) = 2i + 1     hijoDer(i) = 2i + 2
 * </pre>
 * Invariante: cada padre tiene prioridad mayor o igual (saldo menor o igual)
 * que sus hijos, por lo que el minimo siempre esta en {@code heap[0]}.
 *
 * <ul>
 *   <li>{@link #encolar} — se coloca al final y "flota" hacia arriba
 *       intercambiandose con su padre mientras sea menor: O(log n).</li>
 *   <li>{@link #desencolar} — se retira la raiz, se mueve el ultimo elemento a
 *       la raiz y se "hunde" intercambiandolo con su hijo menor: O(log n).</li>
 *   <li>{@link #frente} — consulta la raiz: O(1).</li>
 *   <li>{@link #recorrerPorPrioridad} — extrae todo de una copia (heapsort): O(n log n).</li>
 * </ul>
 * Si el arreglo se llena se duplica su capacidad copiando a mano (O(n)
 * amortizado a O(1) por insercion).
 *
 * <p>En Yaku la llena {@code SuscripcionService.renovacionesPendientes()} (en
 * lugar del antiguo {@code stream().sorted()}) y la usa el panel "Renovaciones
 * pendientes" de Inicio: muestra la cola en orden y "Atender" desencola al
 * primero y abre el dialogo de abono.</p>
 */
public class ColaPrioridadRenovaciones {

    private Suscripcion[] heap;
    private int tamanio;

    public ColaPrioridadRenovaciones() {
        this(8);
    }

    public ColaPrioridadRenovaciones(int capacidadInicial) {
        heap = new Suscripcion[Math.max(1, capacidadInicial)];
    }

    /** Inserta la suscripcion respetando la prioridad (sift-up). O(log n). */
    public void encolar(Suscripcion s) {
        if (s == null) {
            throw new IllegalArgumentException("La suscripcion no puede ser null");
        }
        if (tamanio == heap.length) {
            crecer();
        }
        heap[tamanio] = s;
        flotar(tamanio);
        tamanio++;
    }

    /**
     * Retira y devuelve la suscripcion mas prioritaria (menor saldo). O(log n).
     * @throws IllegalStateException si la cola esta vacia.
     */
    public Suscripcion desencolar() {
        if (tamanio == 0) {
            throw new IllegalStateException("La cola de prioridad esta vacia");
        }
        Suscripcion minimo = heap[0];
        tamanio--;
        heap[0] = heap[tamanio];
        heap[tamanio] = null;
        if (tamanio > 0) {
            hundir(0);
        }
        return minimo;
    }

    /**
     * Consulta la suscripcion mas prioritaria sin retirarla. O(1).
     * @throws IllegalStateException si la cola esta vacia.
     */
    public Suscripcion frente() {
        if (tamanio == 0) {
            throw new IllegalStateException("La cola de prioridad esta vacia");
        }
        return heap[0];
    }

    public boolean estaVacia() {
        return tamanio == 0;
    }

    public int tamanio() {
        return tamanio;
    }

    /**
     * Devuelve todas las suscripciones en orden de prioridad SIN vaciar esta
     * cola: copia el monticulo y desencola de la copia hasta vaciarla
     * (equivale a un heapsort). O(n log n).
     */
    public Suscripcion[] recorrerPorPrioridad() {
        ColaPrioridadRenovaciones copia = new ColaPrioridadRenovaciones(heap.length);
        for (int i = 0; i < tamanio; i++) {
            copia.heap[i] = heap[i];
        }
        copia.tamanio = tamanio;
        Suscripcion[] resultado = new Suscripcion[tamanio];
        for (int i = 0; i < resultado.length; i++) {
            resultado[i] = copia.desencolar();
        }
        return resultado;
    }

    // ---- Operaciones internas del monticulo --------------------------------

    /**
     * true si {@code a} tiene MAS prioridad que {@code b}: menos clases; a
     * igual saldo, AGOTADA antes que ACTIVA; despues, menor id.
     */
    private static boolean masPrioritaria(Suscripcion a, Suscripcion b) {
        if (a.getClasesRestantes() != b.getClasesRestantes()) {
            return a.getClasesRestantes() < b.getClasesRestantes();
        }
        boolean aAgotada = a.getEstado() == EstadoSuscripcion.AGOTADA;
        boolean bAgotada = b.getEstado() == EstadoSuscripcion.AGOTADA;
        if (aAgotada != bAgotada) {
            return aAgotada;
        }
        return a.getId() < b.getId();
    }

    /** Sift-up: sube el elemento i mientras sea mas prioritario que su padre. */
    private void flotar(int i) {
        while (i > 0) {
            int padre = (i - 1) / 2;
            if (!masPrioritaria(heap[i], heap[padre])) {
                break;
            }
            intercambiar(i, padre);
            i = padre;
        }
    }

    /** Sift-down: baja el elemento i intercambiandolo con su hijo mas prioritario. */
    private void hundir(int i) {
        while (true) {
            int izq = 2 * i + 1;
            int der = 2 * i + 2;
            int mejor = i;
            if (izq < tamanio && masPrioritaria(heap[izq], heap[mejor])) {
                mejor = izq;
            }
            if (der < tamanio && masPrioritaria(heap[der], heap[mejor])) {
                mejor = der;
            }
            if (mejor == i) {
                return;
            }
            intercambiar(i, mejor);
            i = mejor;
        }
    }

    private void intercambiar(int i, int j) {
        Suscripcion t = heap[i];
        heap[i] = heap[j];
        heap[j] = t;
    }

    /** Duplica la capacidad copiando elemento a elemento (sin Arrays.copyOf). */
    private void crecer() {
        Suscripcion[] nuevo = new Suscripcion[heap.length * 2];
        for (int i = 0; i < tamanio; i++) {
            nuevo[i] = heap[i];
        }
        heap = nuevo;
    }
}
