package com.yaku.view;

import com.yaku.estructuras.ColaPrioridadRenovaciones;
import com.yaku.estructuras.ListaEnlazadaAsistencias;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Estudiante;
import com.yaku.model.Paquete;
import com.yaku.model.RegistroAsistencia;
import com.yaku.model.Suscripcion;
import com.yaku.repository.RepositorioException;
import com.yaku.service.AsistenciaService;
import com.yaku.service.CatalogoService;
import com.yaku.service.Comando;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.RecepcionService;
import com.yaku.service.SuscripcionService;

import java.util.Scanner;

public class ConsolaView {

    private final Scanner scanner = new Scanner(System.in);
    private final EstudianteService estudianteService;
    private final SuscripcionService suscripcionService;
    private final AsistenciaService asistenciaService;
    private final GestorDeshacer gestorDeshacer;
    private final CatalogoService catalogoService;
    private final RecepcionService recepcionService;

    public ConsolaView(EstudianteService estudianteService,
                       SuscripcionService suscripcionService,
                       AsistenciaService asistenciaService,
                       GestorDeshacer gestorDeshacer,
                       CatalogoService catalogoService,
                       RecepcionService recepcionService) {
        this.estudianteService = estudianteService;
        this.suscripcionService = suscripcionService;
        this.asistenciaService = asistenciaService;
        this.gestorDeshacer = gestorDeshacer;
        this.catalogoService = catalogoService;
        this.recepcionService = recepcionService;
    }

    public void iniciar() {
        int opcion;
        do {
            mostrarMenu();
            opcion = leerEntero("Opcion");
            System.out.println();
            manejarOpcion(opcion);
            if (opcion != 0) pausar();
        } while (opcion != 0);
    }

    private static final int MENU_ANCHO = 34;

    private void mostrarMenu() {
        String borde = "═".repeat(MENU_ANCHO);
        System.out.println("╔" + borde + "╗");
        System.out.printf("║%-" + MENU_ANCHO + "s║%n", "          SISTEMA YAKU");
        System.out.println("╠" + borde + "╣");
        itemMenu(1, "Registrar estudiante");
        itemMenu(2, "Buscar estudiante por ID");
        itemMenu(3, "Buscar estudiante por nombre");
        itemMenu(4, "Listar estudiantes");
        itemMenu(5, "Editar estudiante");
        itemMenu(6, "Eliminar estudiante");
        itemMenu(7, "Abonar clases (paquete)");
        itemMenu(8, "Ver suscripcion");
        itemMenu(9, "Cancelar suscripcion");
        itemMenu(10, "Recepcion: llego un alumno");
        itemMenu(11, "Recepcion: atender siguiente");
        itemMenu(12, "Asistencias del dia");
        itemMenu(13, "Renovaciones pendientes");
        itemMenu(14, rotuloDeshacer());
        itemMenu(0, "Salir");
        System.out.println("╚" + borde + "╝");
    }

    private void itemMenu(int numero, String texto) {
        System.out.printf("║%-" + MENU_ANCHO + "s║%n", String.format(" %2d. %s", numero, texto));
    }

    /** Rotulo de la opcion 14: muestra que accion se desharia, si la hay. */
    private String rotuloDeshacer() {
        String pendiente = gestorDeshacer.descripcionPendiente();
        return pendiente == null ? "Deshacer ultima accion" : "Deshacer: " + pendiente;
    }

    private void manejarOpcion(int opcion) {
        switch (opcion) {
            case 1 -> registrarEstudiante();
            case 2 -> buscarEstudiante();
            case 3 -> buscarEstudiantePorNombre();
            case 4 -> listarEstudiantes();
            case 5 -> editarEstudiante();
            case 6 -> eliminarEstudiante();
            case 7 -> abonarClases();
            case 8 -> verSuscripcion();
            case 9 -> cancelarSuscripcion();
            case 10 -> llegadaARecepcion();
            case 11 -> atenderSiguiente();
            case 12 -> verAsistenciasDelDia();
            case 13 -> reporteSaldoBajo();
            case 14 -> deshacerUltimaAccion();
            case 0 -> System.out.println("Saliendo del sistema. ¡Hasta luego!");
            default -> System.out.println("Opcion no valida. Intente nuevamente.");
        }
    }

    private void registrarEstudiante() {
        System.out.println("--- Registrar nuevo estudiante ---");
        String nombre = leerTexto("Nombre");
        String apellido = leerTexto("Apellido");
        String telefono = leerTexto("Telefono");
        try {
            Estudiante e = estudianteService.registrar(nombre, apellido, telefono);
            System.out.println("Estudiante registrado exitosamente con ID: " + e.getId());
            gestorDeshacer.registrar(new Comando(
                    "Registro de " + e.getId(),
                    () -> estudianteService.descartar(e)));
        } catch (RepositorioException ex) {
            System.out.println("Error al registrar estudiante: " + ex.getMessage());
        }
    }

    private void buscarEstudiante() {
        System.out.println("--- Buscar estudiante por ID ---");
        String id = leerTexto("ID del estudiante (ej: EST001)").toUpperCase();
        try {
            Estudiante e = estudianteService.buscarPorId(id);
            if (e != null) {
                System.out.println(e);
            } else {
                System.out.println("No se encontro ningun estudiante con ID: " + id);
            }
        } catch (RepositorioException ex) {
            System.out.println("Error al buscar estudiante: " + ex.getMessage());
        }
    }

    private void buscarEstudiantePorNombre() {
        System.out.println("--- Buscar estudiante por nombre ---");
        System.out.println("Se busca por apellido (o apellido y nombre), desde el inicio.");
        String texto = leerTexto("Texto a buscar");
        if (texto.isBlank()) {
            System.out.println("Debe ingresar al menos una letra.");
            return;
        }
        try {
            Estudiante[] resultados = estudianteService.buscarPorNombre(texto);
            if (resultados.length == 0) {
                System.out.println("No se encontraron estudiantes que coincidan con: " + texto);
            } else {
                for (Estudiante e : resultados) {
                    System.out.println(e);
                }
                System.out.println("Total: " + resultados.length + " coincidencia(s).");
            }
        } catch (RepositorioException ex) {
            System.out.println("Error al buscar estudiante: " + ex.getMessage());
        }
    }

    private void listarEstudiantes() {
        System.out.println("--- Lista de estudiantes ---");
        try {
            Estudiante[] lista = estudianteService.listarTodos();
            if (lista.length == 0) {
                System.out.println("No hay estudiantes registrados.");
            } else {
                for (Estudiante e : lista) {
                    System.out.println(e);
                }
                System.out.println("Total: " + lista.length + " estudiante(s).");
            }
        } catch (RepositorioException ex) {
            System.out.println("Error al listar estudiantes: " + ex.getMessage());
        }
    }

    private void editarEstudiante() {
        System.out.println("--- Editar estudiante ---");
        String id = leerTexto("ID del estudiante").toUpperCase();
        try {
            Estudiante actual = estudianteService.buscarPorId(id);
            if (actual == null) {
                System.out.println("No se encontro ningun estudiante con ID: " + id);
                return;
            }
            System.out.println("Estudiante actual: " + actual);
            System.out.println("Deje un campo en blanco para mantener el valor actual.");
            // Se guardan los valores previos para poder revertir la edicion.
            String nombreViejo = actual.getNombre();
            String apellidoViejo = actual.getApellido();
            String telefonoViejo = actual.getTelefono();
            String nombre = leerTexto("Nuevo nombre");
            String apellido = leerTexto("Nuevo apellido");
            String telefono = leerTexto("Nuevo telefono");
            estudianteService.editar(id,
                    nombre.isBlank() ? nombreViejo : nombre,
                    apellido.isBlank() ? apellidoViejo : apellido,
                    telefono.isBlank() ? telefonoViejo : telefono);
            System.out.println("Estudiante actualizado correctamente.");
            gestorDeshacer.registrar(new Comando(
                    "Edicion de " + id,
                    () -> estudianteService.editar(id, nombreViejo, apellidoViejo, telefonoViejo)));
        } catch (RepositorioException e) {
            System.out.println("Error al editar estudiante: " + e.getMessage());
        }
    }

    private void eliminarEstudiante() {
        System.out.println("--- Eliminar estudiante ---");
        String id = leerTexto("ID del estudiante").toUpperCase();
        try {
            // Se captura antes de eliminar, para poder restaurarlo si se deshace.
            Estudiante aEliminar = estudianteService.buscarPorId(id);
            switch (estudianteService.eliminar(id)) {
                case NO_EXISTE -> System.out.println("No se encontro ningun estudiante con ID: " + id);
                case TIENE_SUSCRIPCION_ACTIVA -> System.out.println("No se puede eliminar: el estudiante tiene una suscripcion ACTIVA. Cancelela primero.");
                case TIENE_REGISTROS_ASOCIADOS -> System.out.println("No se puede eliminar: el estudiante tiene "
                        + estudianteService.resumenRegistrosAsociados(id) + ". Se conserva su historial.");
                case ELIMINADO -> {
                    System.out.println("Estudiante eliminado correctamente.");
                    gestorDeshacer.registrar(new Comando(
                            "Eliminacion de " + id,
                            () -> estudianteService.restaurar(aEliminar)));
                }
            }
        } catch (RepositorioException e) {
            System.out.println("Error al eliminar estudiante: " + e.getMessage());
        }
    }

    private void deshacerUltimaAccion() {
        System.out.println("--- Deshacer ultima accion ---");
        if (!gestorDeshacer.hayAcciones()) {
            System.out.println("No hay ninguna accion para deshacer.");
            return;
        }
        try {
            Comando deshecho = gestorDeshacer.deshacer();
            System.out.println("Accion deshecha: " + deshecho.descripcion());
        } catch (RepositorioException | IllegalStateException e) {
            System.out.println("No se pudo deshacer la accion: " + e.getMessage());
        }
    }

    private void abonarClases() {
        System.out.println("--- Abonar clases (paquete) ---");
        String id = leerTexto("ID del estudiante").toUpperCase();
        try {
            if (estudianteService.buscarPorId(id) == null) {
                System.out.println("No se encontro ningun estudiante con ID: " + id);
                return;
            }
            Paquete[] catalogo = catalogoService.catalogo().recorrer();
            System.out.println("Paquetes disponibles:");
            for (int i = 0; i < catalogo.length; i++) {
                Paquete p = catalogo[i];
                System.out.printf("  %d. %-13s -> %2d clases (S/ %.2f)%n", i + 1, p.nombre(), p.clases(), p.precio());
            }
            int opcionCustom = catalogo.length + 1;
            System.out.printf("  %d. Personalizado    (S/ %.2f por clase)%n", opcionCustom, Paquete.PRECIO_POR_CLASE);

            int sel = leerEntero("Paquete");
            Paquete elegido;
            if (sel >= 1 && sel <= catalogo.length) {
                elegido = catalogo[sel - 1];
            } else if (sel == opcionCustom) {
                int cantidad = leerEntero("Cantidad de clases");
                if (cantidad <= 0) {
                    System.out.println("Cantidad invalida. Debe ser mayor a 0.");
                    return;
                }
                elegido = Paquete.personalizado(cantidad);
            } else {
                System.out.println("Paquete invalido.");
                return;
            }

            SuscripcionService.Abono abono = suscripcionService.registrarAbono(id, elegido.clases());
            gestorDeshacer.registrar(new Comando("Abono de " + elegido.clases() + " clases a " + id,
                    () -> suscripcionService.deshacerAbono(abono)));
            Suscripcion s = abono.suscripcion();
            System.out.printf("Abonadas %d clases (%s, S/ %.2f). Saldo actual: %d clases.%n",
                    elegido.clases(), elegido.nombre(), elegido.precio(), s.getClasesRestantes());
        } catch (RepositorioException e) {
            System.out.println("Error al abonar clases: " + e.getMessage());
        }
    }

    private void verSuscripcion() {
        System.out.println("--- Ver suscripcion de un estudiante ---");
        String id = leerTexto("ID del estudiante").toUpperCase();
        try {
            Suscripcion s = suscripcionService.obtenerSuscripcion(id);
            if (s != null) {
                System.out.println(s);
                EstadoSuscripcion[] siguientes = suscripcionService.siguientesEstados(s.getEstado());
                if (siguientes.length == 0) {
                    System.out.println("Puede pasar a: (ningun estado)");
                } else {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < siguientes.length; i++) {
                        sb.append(i == 0 ? "" : ", ").append(siguientes[i]);
                    }
                    System.out.println("Puede pasar a: [" + sb + "]");
                }
            } else {
                System.out.println("El estudiante no tiene suscripcion registrada.");
            }
        } catch (RepositorioException e) {
            System.out.println("Error al consultar suscripcion: " + e.getMessage());
        }
    }

    private void cancelarSuscripcion() {
        System.out.println("--- Cancelar suscripcion ---");
        String id = leerTexto("ID del estudiante").toUpperCase();
        try {
            switch (suscripcionService.cancelar(id)) {
                case NO_EXISTE -> System.out.println("El estudiante no tiene suscripcion registrada.");
                case YA_CANCELADA -> System.out.println("La suscripcion ya estaba cancelada.");
                case CANCELADA -> System.out.println("Suscripcion cancelada. El saldo de clases queda anulado.");
            }
        } catch (RepositorioException e) {
            System.out.println("Error al cancelar suscripcion: " + e.getMessage());
        }
    }

    /** "Llego": encola al alumno en la fila de recepcion (cola FIFO). */
    private void llegadaARecepcion() {
        System.out.println("--- Recepcion: llego un alumno ---");
        String id = leerTexto("ID del estudiante").toUpperCase();
        if (estudianteService.buscarPorId(id) == null) {
            System.out.println("No se encontro ningun estudiante con ID: " + id);
            return;
        }
        if (recepcionService.llega(id) == RecepcionService.ResultadoLlegada.YA_EN_FILA) {
            System.out.println("El alumno ya esta en la fila.");
        } else {
            System.out.println("En fila. Personas esperando: " + recepcionService.enFila());
        }
    }

    /** "Atender siguiente": desencola al primero y registra su asistencia. */
    private void atenderSiguiente() {
        System.out.println("--- Recepcion: atender siguiente ---");
        try {
            RecepcionService.Atencion at = recepcionService.atenderSiguiente();
            if (at == null) {
                System.out.println("La fila esta vacia.");
                return;
            }
            String id = at.llegada().estudianteId();
            System.out.println("Atendiendo a " + id + " (llego " + at.llegada().hora() + ").");
            AsistenciaService.Registro r = at.registro();
            switch (r.resultado()) {
                case SIN_SUSCRIPCION_ACTIVA -> System.out.println("No se registro la asistencia: no tiene suscripcion ACTIVA con clases. Salio de la fila; derivelo a abonar (opcion 7).");
                case SIN_CLASES -> System.out.println("No se registro la asistencia: no tiene clases restantes. Salio de la fila; derivelo a abonar (opcion 7).");
                case REGISTRADA -> {
                    System.out.printf("Asistencia registrada. Fecha: %s | Hora: %s | Clases restantes: %d%n",
                            r.asistencia().getFecha(), r.asistencia().getHora(), r.clasesRestantes());
                    if (r.agotada()) {
                        System.out.println("Aviso: la suscripcion ha sido marcada como AGOTADA (sin clases restantes).");
                    }
                }
            }
        } catch (RepositorioException e) {
            System.out.println("Error al registrar asistencia: " + e.getMessage());
        }
    }

    private void verAsistenciasDelDia() {
        System.out.println("--- Asistencias registradas hoy ---");
        try {
            ListaEnlazadaAsistencias lista = asistenciaService.asistenciasDeHoy();
            if (lista.estaVacia()) {
                System.out.println("No hay asistencias registradas hoy.");
            } else {
                for (RegistroAsistencia a : lista.recorrer()) {
                    System.out.println(a);
                }
                System.out.println("Total: " + lista.obtenerTamanio() + " asistencia(s).");
            }
        } catch (RepositorioException e) {
            System.out.println("Error al obtener asistencias del dia: " + e.getMessage());
        }
    }

    private void reporteSaldoBajo() {
        System.out.println("--- Renovaciones pendientes (saldo <= "
                + SuscripcionService.UMBRAL_SALDO_BAJO + " clases) ---");
        try {
            ColaPrioridadRenovaciones cola = suscripcionService.renovacionesPendientes();
            int total = cola.tamanio();
            if (cola.estaVacia()) {
                System.out.println("No hay suscripciones con saldo bajo. Todo en orden.");
            } else {
                // Se desencola: sale primero la suscripcion con menos clases.
                while (!cola.estaVacia()) {
                    Suscripcion s = cola.desencolar();
                    Estudiante e = estudianteService.buscarPorId(s.getEstudianteId());
                    String nombre = (e != null) ? e.getNombre() + " " + e.getApellido() : "(estudiante desconocido)";
                    System.out.printf("[%s] %-22s | Clases restantes: %2d | Estado: %s%n",
                            s.getEstudianteId(), nombre, s.getClasesRestantes(), s.getEstado());
                }
                System.out.println("Total: " + total + " suscripcion(es) por renovar.");
            }
        } catch (RepositorioException e) {
            System.out.println("Error al generar el reporte: " + e.getMessage());
        }
    }

    private String leerTexto(String etiqueta) {
        System.out.print(etiqueta + ": ");
        return scanner.nextLine().trim();
    }

    private int leerEntero(String etiqueta) {
        System.out.print(etiqueta + ": ");
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void pausar() {
        System.out.println();
        System.out.print("Presione ENTER para continuar...");
        scanner.nextLine();
        System.out.println();
    }
}
