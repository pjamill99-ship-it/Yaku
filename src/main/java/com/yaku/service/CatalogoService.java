package com.yaku.service;

import com.yaku.estructuras.CatalogoPaquetes;
import com.yaku.model.Paquete;
import com.yaku.repository.IPaqueteRepository;

/**
 * Catalogo de paquetes de clases de la academia sobre el arreglo propio
 * {@link CatalogoPaquetes} ({@code Paquete[10]} + contador).
 *
 * <p>Por que un arreglo: el catalogo es pequeño y de tamaño acotado (la
 * academia ofrece a lo sumo {@value #CAPACIDAD} paquetes), se muestra entero
 * en orden y se accede por posicion (la fila elegida en la tabla o en el
 * dialogo de abono), que en un arreglo es O(1).</p>
 *
 * <p>Flujo: tabla {@code paquetes} → objetos {@link Paquete} → arreglo (al
 * iniciar). Cada cambio se aplica primero en el arreglo (insertar, actualizar,
 * eliminar con desplazamiento, fusionar) y despues se persiste el arreglo
 * completo. Antes de cada cambio se guarda una COPIA del arreglo
 * ({@link CatalogoPaquetes#copiar()}); la vista la apila en el deshacer para
 * poder restaurar el catalogo anterior con {@link #restaurar}.</p>
 */
public class CatalogoService {

    /** Capacidad fija del arreglo del catalogo. */
    public static final int CAPACIDAD = CatalogoPaquetes.CAPACIDAD_POR_DEFECTO;

    /** Desenlaces de un cambio en el catalogo; el texto lo pone la vista. */
    public enum Resultado { HECHO, NOMBRE_REPETIDO, CATALOGO_LLENO, SIN_CAMBIOS }

    /**
     * Resultado de un cambio: que paso y la copia del catalogo tal como estaba
     * antes (para el deshacer); {@code anterior} es null si no hubo cambio.
     */
    public record Cambio(Resultado resultado, CatalogoPaquetes anterior, int agregados) {}

    private final IPaqueteRepository repositorio;
    private CatalogoPaquetes catalogo = new CatalogoPaquetes(CAPACIDAD);

    public CatalogoService(IPaqueteRepository repositorio) {
        this.repositorio = repositorio;
        for (Paquete p : repositorio.listarTodos()) {   // transporte JDBC → arreglo
            catalogo.insertar(p);
        }
        if (catalogo.estaVacio()) {
            catalogo = CatalogoPaquetes.estandar();
            persistir();
        }
    }

    /** Catalogo vigente (las vistas lo recorren; los cambios pasan por este servicio). */
    public CatalogoPaquetes catalogo() {
        return catalogo;
    }

    /** Inserta al final del arreglo si hay espacio y el nombre no existe. O(n). */
    public Cambio agregar(Paquete p) {
        if (catalogo.buscarPorNombre(p.nombre()) != -1) {
            return new Cambio(Resultado.NOMBRE_REPETIDO, null, 0);
        }
        if (catalogo.estaLleno()) {
            return new Cambio(Resultado.CATALOGO_LLENO, null, 0);
        }
        CatalogoPaquetes anterior = catalogo.copiar();
        catalogo.insertar(p);
        persistir();
        return new Cambio(Resultado.HECHO, anterior, 1);
    }

    /** Sobrescribe la posicion {@code indice}. O(n) por la verificacion de nombre. */
    public Cambio editar(int indice, Paquete p) {
        int repetido = catalogo.buscarPorNombre(p.nombre());
        if (repetido != -1 && repetido != indice) {
            return new Cambio(Resultado.NOMBRE_REPETIDO, null, 0);
        }
        CatalogoPaquetes anterior = catalogo.copiar();
        catalogo.actualizar(indice, p);
        persistir();
        return new Cambio(Resultado.HECHO, anterior, 0);
    }

    /** Elimina la posicion {@code indice} desplazando los siguientes a la izquierda. O(n). */
    public Cambio eliminar(int indice) {
        CatalogoPaquetes anterior = catalogo.copiar();
        catalogo.eliminar(indice);
        persistir();
        return new Cambio(Resultado.HECHO, anterior, 0);
    }

    /** Ordena el arreglo por precio por clase (insercion) y lo persiste. O(n²). */
    public Cambio ordenarPorPrecioPorClase() {
        CatalogoPaquetes anterior = catalogo.copiar();
        catalogo.ordenarPorPrecioPorClase();
        persistir();
        return new Cambio(Resultado.HECHO, anterior, 0);
    }

    /** Paquetes promocionales de temporada que se pueden importar al catalogo. */
    public static CatalogoPaquetes promocionesDeTemporada() {
        CatalogoPaquetes promo = new CatalogoPaquetes(4);
        promo.insertar(new Paquete("Verano 16", 16, 144.0));   // S/ 9.00 por clase
        promo.insertar(new Paquete("Verano 30", 30, 225.0));   // S/ 7.50 por clase
        promo.insertar(new Paquete("Estandar 24", 24, 200.0)); // ya existe: no se duplica
        return promo;
    }

    /**
     * "Importar paquetes promocionales": fusiona el arreglo vigente con el de
     * promociones sin duplicar nombres ({@link CatalogoPaquetes#fusionar}). Si
     * el resultado no cabe en la capacidad fija, no se aplica.
     */
    public Cambio importarPromociones() {
        CatalogoPaquetes fusion = catalogo.fusionar(promocionesDeTemporada());
        int agregados = fusion.tamanio() - catalogo.tamanio();
        if (agregados == 0) {
            return new Cambio(Resultado.SIN_CAMBIOS, null, 0);
        }
        if (fusion.tamanio() > CAPACIDAD) {
            return new Cambio(Resultado.CATALOGO_LLENO, null, 0);
        }
        CatalogoPaquetes anterior = catalogo.copiar();
        CatalogoPaquetes nuevo = new CatalogoPaquetes(CAPACIDAD);
        for (Paquete p : fusion.recorrer()) {
            nuevo.insertar(p);
        }
        catalogo = nuevo;
        persistir();
        return new Cambio(Resultado.HECHO, anterior, agregados);
    }

    /** Deshacer: vuelve al catalogo copiado antes del cambio y lo persiste. */
    public void restaurar(CatalogoPaquetes anterior) {
        catalogo = anterior.copiar();
        persistir();
    }

    private void persistir() {
        repositorio.reemplazarTodos(catalogo.recorrer());
    }
}
