package com.yaku.model;

/**
 * Paquete de clases que un estudiante puede abonar a su saldo de suscripcion.
 *
 * El precio es solo informativo (en soles) — no existe logica de pago. Los
 * paquetes estandar ofrecen un mejor precio por clase que el personalizado.
 *
 * El catalogo de paquetes ya no es una {@code List.of(...)}: vive en la
 * estructura propia {@link com.yaku.estructuras.CatalogoPaquetes} (arreglo de
 * capacidad fija), que administra {@code SuscripcionService}.
 */
public record Paquete(String nombre, int clases, double precio) {

    /** Precio por clase de un paquete personalizado (sin descuento), en soles. */
    public static final double PRECIO_POR_CLASE = 15.0;

    /** Construye un paquete personalizado con la cantidad de clases indicada. */
    public static Paquete personalizado(int clases) {
        return new Paquete("Personalizado", clases, clases * PRECIO_POR_CLASE);
    }
}
