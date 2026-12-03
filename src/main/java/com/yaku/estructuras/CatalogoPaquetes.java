package com.yaku.estructuras;

import com.yaku.model.Paquete;

/**
 * Catalogo de paquetes de clases implementado sobre un ARREGLO ESTATICO
 * ({@code Paquete[]}) de capacidad fija y un contador de elementos usados.
 *
 * <p>Representacion: las posiciones {@code 0 .. cantidad-1} del arreglo estan
 * ocupadas y son contiguas (no hay "huecos"); las posiciones
 * {@code cantidad .. capacidad-1} estan libres ({@code null}). Mantener los
 * elementos contiguos permite recorrer con un simple {@code for} y acceder a
 * cualquier paquete por indice en O(1).</p>
 *
 * <p>Operaciones y su complejidad (n = cantidad de paquetes):</p>
 * <ul>
 *   <li>{@link #insertar} — escribe en {@code datos[cantidad]}: O(1).</li>
 *   <li>{@link #actualizar} — sobrescribe una posicion: O(1).</li>
 *   <li>{@link #eliminar} — desplaza a la izquierda los elementos posteriores
 *       para no dejar huecos: O(n).</li>
 *   <li>{@link #buscarPorClases} / {@link #buscarPorNombre} — busqueda
 *       secuencial (lineal): O(n).</li>
 *   <li>{@link #copiar} — copia elemento a elemento (sin {@code Arrays.copyOf}): O(n).</li>
 *   <li>{@link #ordenarPorPrecioPorClase} — ordenamiento por insercion: O(n²).</li>
 *   <li>{@link #fusionar} — une dos catalogos sin repetir nombres: O(n·m).</li>
 * </ul>
 *
 * <p>En Yaku es el catalogo que ven todas las pantallas (Suscripciones, dialogo
 * de abono y consola) y que se administra desde "Gestionar catalogo".</p>
 */
public class CatalogoPaquetes {

    /** Capacidad por defecto del arreglo. */
    public static final int CAPACIDAD_POR_DEFECTO = 10;

    private final Paquete[] datos;
    private int cantidad;

    /** Crea un catalogo vacio con la capacidad por defecto (10). */
    public CatalogoPaquetes() {
        this(CAPACIDAD_POR_DEFECTO);
    }

    /** Crea un catalogo vacio con la capacidad indicada (mayor que 0). */
    public CatalogoPaquetes(int capacidad) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad debe ser mayor que 0");
        }
        this.datos = new Paquete[capacidad];
        this.cantidad = 0;
    }

    /** Catalogo estandar de la academia (el que antes devolvia Paquete.catalogo()). */
    public static CatalogoPaquetes estandar() {
        CatalogoPaquetes c = new CatalogoPaquetes();
        c.insertar(new Paquete("Estandar 12", 12, 120.0));   // S/ 10.00 por clase
        c.insertar(new Paquete("Estandar 24", 24, 200.0));   // S/  8.33 por clase
        c.insertar(new Paquete("Intensivo 36", 36, 270.0));  // S/  7.50 por clase
        return c;
    }

    // ---- Consultas basicas -------------------------------------------------

    public int tamanio() {
        return cantidad;
    }

    public int capacidad() {
        return datos.length;
    }

    public boolean estaVacio() {
        return cantidad == 0;
    }

    public boolean estaLleno() {
        return cantidad == datos.length;
    }

    /**
     * Acceso directo por indice: O(1).
     * @throws IndexOutOfBoundsException si el indice no esta en 0..tamanio()-1.
     */
    public Paquete obtener(int indice) {
        validarIndice(indice);
        return datos[indice];
    }

    // ---- Insercion, actualizacion y eliminacion ---------------------------

    /**
     * Inserta el paquete al final de la parte ocupada del arreglo.
     * Algoritmo: si hay espacio, {@code datos[cantidad] = p; cantidad++}. O(1).
     *
     * @return true si se inserto; false si el arreglo esta lleno (capacidad fija).
     */
    public boolean insertar(Paquete paquete) {
        validarPaquete(paquete);
        if (estaLleno()) {
            return false;
        }
        datos[cantidad] = paquete;
        cantidad++;
        return true;
    }

    /**
     * Reemplaza el paquete de la posicion indicada. O(1).
     * @return el paquete que habia antes en esa posicion.
     * @throws IndexOutOfBoundsException si el indice no es valido.
     */
    public Paquete actualizar(int indice, Paquete paquete) {
        validarIndice(indice);
        validarPaquete(paquete);
        Paquete anterior = datos[indice];
        datos[indice] = paquete;
        return anterior;
    }

    /**
     * Elimina el paquete de la posicion indicada.
     *
     * Algoritmo (eliminacion con desplazamiento): cada elemento a la derecha
     * de {@code indice} se copia una posicion a la izquierda
     * ({@code datos[i] = datos[i+1]}), se limpia la ultima posicion ocupada y se
     * decrementa el contador. Asi los elementos siguen contiguos. O(n).
     *
     * @return el paquete eliminado.
     * @throws IndexOutOfBoundsException si el indice no es valido.
     */
    public Paquete eliminar(int indice) {
        validarIndice(indice);
        Paquete eliminado = datos[indice];
        for (int i = indice; i < cantidad - 1; i++) {
            datos[i] = datos[i + 1];
        }
        datos[cantidad - 1] = null;
        cantidad--;
        return eliminado;
    }

    // ---- Recorrido y busqueda ---------------------------------------------

    /**
     * Recorrido secuencial de la parte ocupada. Devuelve un arreglo nuevo de
     * tamanio exacto con los paquetes en su orden actual. O(n).
     */
    public Paquete[] recorrer() {
        Paquete[] resultado = new Paquete[cantidad];
        for (int i = 0; i < cantidad; i++) {
            resultado[i] = datos[i];
        }
        return resultado;
    }

    /**
     * Busqueda secuencial: compara uno a uno desde la posicion 0 hasta
     * encontrar el primer paquete con esa cantidad de clases. O(n).
     * @return el indice encontrado, o -1 si no existe.
     */
    public int buscarPorClases(int clases) {
        for (int i = 0; i < cantidad; i++) {
            if (datos[i].clases() == clases) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Busqueda secuencial por nombre (sin distinguir mayusculas/minusculas). O(n).
     * @return el indice encontrado, o -1 si no existe.
     */
    public int buscarPorNombre(String nombre) {
        if (nombre == null) {
            return -1;
        }
        String buscado = nombre.trim();
        for (int i = 0; i < cantidad; i++) {
            if (datos[i].nombre().equalsIgnoreCase(buscado)) {
                return i;
            }
        }
        return -1;
    }

    // ---- Copia, comparacion, ordenamiento y fusion -------------------------

    /**
     * Copia manual: crea un arreglo nuevo de la misma capacidad y copia cada
     * referencia con un bucle (no usa {@code Arrays.copyOf} ni {@code clone}).
     * Los {@link Paquete} son inmutables (record), por lo que basta copiar las
     * referencias. O(n).
     */
    public CatalogoPaquetes copiar() {
        CatalogoPaquetes copia = new CatalogoPaquetes(datos.length);
        for (int i = 0; i < cantidad; i++) {
            copia.datos[i] = datos[i];
        }
        copia.cantidad = cantidad;
        return copia;
    }

    /** Precio por clase de un paquete (precio / clases). */
    public static double precioPorClase(Paquete p) {
        return p.precio() / p.clases();
    }

    /**
     * Compara dos paquetes por su precio por clase.
     * @return negativo si {@code a} es mas barato por clase que {@code b},
     *         0 si cuestan lo mismo y positivo si {@code a} es mas caro.
     */
    public static int compararPorPrecioPorClase(Paquete a, Paquete b) {
        return Double.compare(precioPorClase(a), precioPorClase(b));
    }

    /** Compara por precio por clase los paquetes de las posiciones {@code i} y {@code j}. */
    public int compararPorPrecioPorClase(int i, int j) {
        return compararPorPrecioPorClase(obtener(i), obtener(j));
    }

    /**
     * Ordena el catalogo de menor a mayor precio por clase con el algoritmo de
     * INSERCION: para cada posicion i se toma {@code clave = datos[i]} y se
     * desplazan a la derecha los elementos anteriores mas caros, hasta encontrar
     * el hueco donde va la clave. Es estable (no altera el orden de empates).
     * O(n²) en el peor caso, O(n) si ya esta ordenado.
     */
    public void ordenarPorPrecioPorClase() {
        for (int i = 1; i < cantidad; i++) {
            Paquete clave = datos[i];
            int j = i - 1;
            while (j >= 0 && compararPorPrecioPorClase(datos[j], clave) > 0) {
                datos[j + 1] = datos[j];
                j--;
            }
            datos[j + 1] = clave;
        }
    }

    /**
     * Indice del paquete con el menor precio por clase (busqueda lineal del minimo). O(n).
     * @return el indice, o -1 si el catalogo esta vacio.
     */
    public int indiceMejorPrecio() {
        if (cantidad == 0) {
            return -1;
        }
        int mejor = 0;
        for (int i = 1; i < cantidad; i++) {
            if (compararPorPrecioPorClase(datos[i], datos[mejor]) < 0) {
                mejor = i;
            }
        }
        return mejor;
    }

    /**
     * Fusiona este catalogo con otro y devuelve un catalogo NUEVO (ninguno de
     * los dos originales se modifica).
     *
     * Algoritmo: se crea un arreglo con capacidad = capacidad propia + capacidad
     * del otro; se copian primero todos los paquetes propios y luego los del
     * otro que no esten ya (busqueda secuencial por nombre, para no duplicar).
     * O(n·m) por la busqueda de duplicados.
     */
    public CatalogoPaquetes fusionar(CatalogoPaquetes otro) {
        if (otro == null) {
            return copiar();
        }
        CatalogoPaquetes resultado = new CatalogoPaquetes(datos.length + otro.datos.length);
        for (int i = 0; i < cantidad; i++) {
            resultado.insertar(datos[i]);
        }
        for (int i = 0; i < otro.cantidad; i++) {
            Paquete p = otro.datos[i];
            if (resultado.buscarPorNombre(p.nombre()) == -1) {
                resultado.insertar(p);
            }
        }
        return resultado;
    }

    // ---- Validaciones ------------------------------------------------------

    private void validarIndice(int indice) {
        if (indice < 0 || indice >= cantidad) {
            throw new IndexOutOfBoundsException(
                    "Indice " + indice + " fuera de rango (0.." + (cantidad - 1) + ")");
        }
    }

    private void validarPaquete(Paquete p) {
        if (p == null) {
            throw new IllegalArgumentException("El paquete no puede ser null");
        }
        if (p.clases() <= 0 || p.precio() < 0) {
            throw new IllegalArgumentException("El paquete debe tener clases > 0 y precio >= 0");
        }
    }
}
