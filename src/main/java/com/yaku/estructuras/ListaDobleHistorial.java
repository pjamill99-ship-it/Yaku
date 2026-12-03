package com.yaku.estructuras;

import com.yaku.model.RegistroAsistencia;

/**
 * LISTA DOBLEMENTE ENLAZADA con el historial de asistencias de UN alumno, con
 * un CURSOR para navegarla en ambos sentidos.
 *
 * <p>Cada {@link Nodo} conoce a su {@code anterior} y a su {@code siguiente};
 * la lista guarda referencias a la {@code cabeza} (primera asistencia) y a la
 * {@code cola} (ultima). El cursor apunta al nodo "actual" que se muestra en
 * pantalla.</p>
 *
 * <pre>
 *  null◀─[ 01/12 ]◀─▶[ 02/12 ]◀─▶[ 03/12 ]─▶null
 *         cabeza        cursor       cola
 * </pre>
 *
 * <p>Gracias al doble enlace, {@link #avanzar()} y {@link #retroceder()} son
 * O(1) (en una lista simple retroceder costaria O(n)), y se puede recorrer de
 * principio a fin ({@link #recorrerAdelante()}) o de fin a principio
 * ({@link #recorrerAtras()}) en O(n).</p>
 *
 * <p>Por que una lista doble: el historial se consulta como una "linea de
 * tiempo" que se recorre en AMBOS sentidos desde cualquier punto. En Yaku, la
 * accion "Historial" de cada fila de Estudiantes carga todas las asistencias
 * del alumno (de la mas antigua a la mas reciente) y los botones
 * "◀ Anterior / Siguiente ▶ / Primera / Ultima" mueven el cursor.</p>
 */
public class ListaDobleHistorial {

    /** Nodo doble: el dato y los enlaces al nodo anterior y al siguiente. */
    private static final class Nodo {
        final RegistroAsistencia dato;
        Nodo anterior;
        Nodo siguiente;

        Nodo(RegistroAsistencia dato) {
            this.dato = dato;
        }
    }

    private final String estudianteId;
    private Nodo cabeza;
    private Nodo cola;
    private Nodo cursor;
    private int posicionCursor;   // 1..tamanio (0 si la lista esta vacia)
    private int tamanio;

    /** @param estudianteId alumno al que pertenece el historial. */
    public ListaDobleHistorial(String estudianteId) {
        this.estudianteId = estudianteId;
    }

    public String getEstudianteId() {
        return estudianteId;
    }

    /**
     * Inserta al final: el nuevo nodo apunta hacia atras a la cola actual
     * ({@code nuevo.anterior = cola}) y la cola apunta hacia adelante al nuevo
     * ({@code cola.siguiente = nuevo}); luego el nuevo pasa a ser la cola.
     * Si es el primer elemento, el cursor queda sobre el. O(1).
     */
    public void insertarAlFinal(RegistroAsistencia registro) {
        if (registro == null) {
            throw new IllegalArgumentException("El registro no puede ser null");
        }
        Nodo nuevo = new Nodo(registro);
        if (cabeza == null) {
            cabeza = nuevo;
            cursor = nuevo;
            posicionCursor = 1;
        } else {
            nuevo.anterior = cola;
            cola.siguiente = nuevo;
        }
        cola = nuevo;
        tamanio++;
    }

    /** Dato bajo el cursor, o null si la lista esta vacia. O(1). */
    public RegistroAsistencia actual() {
        return cursor == null ? null : cursor.dato;
    }

    /**
     * Mueve el cursor al nodo siguiente ({@code cursor = cursor.siguiente}). O(1).
     * @return true si se movio; false si ya estaba en el ultimo (o vacia).
     */
    public boolean avanzar() {
        if (cursor == null || cursor.siguiente == null) {
            return false;
        }
        cursor = cursor.siguiente;
        posicionCursor++;
        return true;
    }

    /**
     * Mueve el cursor al nodo anterior ({@code cursor = cursor.anterior}). O(1).
     * @return true si se movio; false si ya estaba en el primero (o vacia).
     */
    public boolean retroceder() {
        if (cursor == null || cursor.anterior == null) {
            return false;
        }
        cursor = cursor.anterior;
        posicionCursor--;
        return true;
    }

    /** Coloca el cursor en la cabeza (primera asistencia). O(1). */
    public void irAlInicio() {
        cursor = cabeza;
        posicionCursor = cabeza == null ? 0 : 1;
    }

    /** Coloca el cursor en la cola (ultima asistencia). O(1). */
    public void irAlFinal() {
        cursor = cola;
        posicionCursor = tamanio;
    }

    public boolean tieneSiguiente() {
        return cursor != null && cursor.siguiente != null;
    }

    public boolean tieneAnterior() {
        return cursor != null && cursor.anterior != null;
    }

    /** Posicion del cursor contando desde 1, o 0 si la lista esta vacia. */
    public int posicionActual() {
        return posicionCursor;
    }

    public int tamanio() {
        return tamanio;
    }

    public boolean estaVacia() {
        return tamanio == 0;
    }

    /** Recorrido de la cabeza a la cola siguiendo {@code siguiente}. O(n). */
    public RegistroAsistencia[] recorrerAdelante() {
        RegistroAsistencia[] resultado = new RegistroAsistencia[tamanio];
        int i = 0;
        for (Nodo n = cabeza; n != null; n = n.siguiente) {
            resultado[i++] = n.dato;
        }
        return resultado;
    }

    /** Recorrido de la cola a la cabeza siguiendo {@code anterior}. O(n). */
    public RegistroAsistencia[] recorrerAtras() {
        RegistroAsistencia[] resultado = new RegistroAsistencia[tamanio];
        int i = 0;
        for (Nodo n = cola; n != null; n = n.anterior) {
            resultado[i++] = n.dato;
        }
        return resultado;
    }
}
