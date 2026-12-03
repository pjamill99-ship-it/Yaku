package com.yaku.ui;

import com.yaku.estructuras.NodoPrograma;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Estudiante;
import com.yaku.model.Suscripcion;
import com.yaku.repository.RepositorioException;
import com.yaku.service.AsistenciaService;
import com.yaku.service.Comando;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.HorarioService;
import com.yaku.service.ProgramaService;
import com.yaku.service.SuscripcionService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

import java.io.File;
import java.io.IOException;
import java.util.Optional;

/**
 * Modulo de gestion de estudiantes (rediseno Claude Design).
 *
 * La tabla se construye como un "grid" (header + filas HBox con las mismas
 * anchuras de columna) para reproducir exactamente el {@code display:grid} del
 * prototipo: padding 12x22, gap 12, y header alineado a plomo con las filas.
 *
 * Los datos vienen del recorrido en-orden del BST del servicio (orden por
 * apellido/nombre); el buscador usa la busqueda por prefijo del mismo arbol.
 * Registrar/editar/eliminar apilan su accion inversa en el {@link GestorDeshacer}.
 *
 * A la derecha, el panel "Programas" ({@link ProgramasPanel}, arbol binario):
 * al elegir un programa la tabla muestra solo sus alumnos y los de todo su
 * subarbol. El nivel de cada alumno se elige en el registro/edicion con un
 * combo cuyo orden es el recorrido INORDEN del arbol.
 */
public class EstudiantesVista extends VBox {

    // Anchos fijos de columna; ALUMNO y NIVEL son flexibles (crecen).
    private static final double W_ID = 76, W_SUS = 118, W_SALDO = 50, W_ACC = 262;

    private final EstudianteService servicio;
    private final SuscripcionService suscripciones;
    private final GestorDeshacer gestor;
    private final HorarioService horarios;
    private final ProgramaService programas;
    private final AsistenciaService asistencias;
    private ProgramasPanel panelProgramas;
    /** Programa elegido en el arbol (null = todos). */
    private NodoPrograma filtroPrograma;

    private final TextField busqueda = new TextField();
    private final Label subtitulo = new Label();
    private final VBox cuerpo = new VBox();   // filas de la tabla

    public EstudiantesVista(EstudianteService servicio,
                            SuscripcionService suscripciones,
                            HorarioService horarios,
                            ProgramaService programas,
                            AsistenciaService asistencias,
                            GestorDeshacer gestor) {
        this.asistencias = asistencias;
        this.horarios = horarios;
        this.programas = programas;
        this.servicio = servicio;
        this.suscripciones = suscripciones;
        this.gestor = gestor;

        setSpacing(0);
        HBox encabezado = construirEncabezado();
        HBox buscador = construirBuscador();
        VBox tabla = construirTabla();
        VBox principal = new VBox(buscador, tabla);
        VBox.setMargin(buscador, new Insets(0, 0, 16, 0));
        VBox.setVgrow(tabla, Priority.ALWAYS);   // la tabla llena el alto disponible
        HBox.setHgrow(principal, Priority.ALWAYS);
        panelProgramas = new ProgramasPanel(programas, n -> {
            filtroPrograma = n;
            refrescar();
        }, this::refrescar);
        HBox cuerpoPantalla = new HBox(18, principal, panelProgramas);
        VBox.setVgrow(cuerpoPantalla, Priority.ALWAYS);
        getChildren().addAll(encabezado, cuerpoPantalla);
        VBox.setMargin(encabezado, new Insets(0, 0, 20, 0));

        refrescar();
    }

    // ---- Encabezado: titulo + subtitulo + boton registrar ------------------

    private HBox construirEncabezado() {
        Label titulo = new Label("Estudiantes");
        titulo.getStyleClass().add("h1");
        subtitulo.getStyleClass().add("subtitle");

        VBox textos = new VBox(5, titulo, subtitulo);

        Region espaciador = new Region();
        HBox.setHgrow(espaciador, Priority.ALWAYS);

        Button registrar = new Button("+ Registrar alumno");
        registrar.getStyleClass().add("btn-primary");
        registrar.setOnAction(e -> registrarEstudiante());
        Button exportar = new Button("Exportar padrón");
        exportar.getStyleClass().add("btn-secondary");
        exportar.setOnAction(e -> exportarPadron());
        Button importar = new Button("Importar padrón");
        importar.getStyleClass().add("btn-secondary");
        importar.setOnAction(e -> importarPadron());

        HBox fila = new HBox(10, textos, espaciador, exportar, importar, registrar);
        fila.setAlignment(Pos.BOTTOM_LEFT);   // align-items:flex-end del prototipo
        return fila;
    }

    // ---- Buscador ----------------------------------------------------------

    private HBox construirBuscador() {
        Label lupa = new Label("⌕");
        lupa.setStyle("-fx-text-fill:#9aa5a8; -fx-font-size:16px;");

        busqueda.setPromptText("Buscar por apellido...");
        HBox.setHgrow(busqueda, Priority.ALWAYS);
        busqueda.textProperty().addListener((obs, viejo, nuevo) -> refrescar());

        HBox caja = new HBox(lupa, busqueda);
        caja.getStyleClass().add("search-box");
        caja.setAlignment(Pos.CENTER_LEFT);
        caja.setMaxWidth(420);
        return caja;
    }

    // ---- Tabla (grid) ------------------------------------------------------

    private VBox construirTabla() {
        VBox tabla = new VBox(construirHead(), cuerpo);
        tabla.getStyleClass().add("grid-table");
        VBox.setVgrow(cuerpo, Priority.ALWAYS);
        return tabla;
    }

    private HBox construirHead() {
        HBox head = filaBase("grid-head");
        head.getChildren().addAll(
                fijo(th("ID"), W_ID),
                flex(th("ALUMNO / TELÉFONO")),
                flex(th("NIVEL")),
                fijo(th("SUSCRIPCIÓN"), W_SUS),
                fijo(th("SALDO"), W_SALDO),
                fijo(new Region(), W_ACC));   // columna de acciones sin titulo
        return head;
    }

    private HBox construirFila(Estudiante e) {
        HBox fila = filaBase("grid-row");

        Region idCel = fijo(celda(e.getId(), "cell-id"), W_ID);
        Label tel = celda(e.getTelefono(), "cell-mono");
        tel.setStyle("-fx-font-size:11.5px; -fx-text-fill:#8a999d;");
        VBox nomTel = new VBox(1, celda(e.getApellido() + ", " + e.getNombre(), "cell-name"), tel);
        nomTel.setAlignment(Pos.CENTER_LEFT);
        Region nomCel = flex(nomTel);
        Label nivel = celda(programas.nombreNivel(e.getNivelId()), null);
        if (e.getNivelId() == null) {
            nivel.setStyle("-fx-text-fill:#9aa5a8;");
        }
        Region nivCel = flex(nivel);

        Suscripcion s = suscripciones.obtenerSuscripcion(e.getId());

        HBox susCel = new HBox(badge(s));
        susCel.setAlignment(Pos.CENTER_LEFT);
        fijo(susCel, W_SUS);

        Label saldo = celda(s == null ? "—" : String.valueOf(s.getClasesRestantes()), "cell-mono");
        fijo(saldo, W_SALDO);

        Button horario = TablaGrid.botonPill("Horario", false);
        horario.setOnAction(ev -> {
            if (DialogoHorario.mostrar(e, horarios)) {
                refrescar();
            }
        });
        Button historial = TablaGrid.botonPill("Historial", false);
        historial.setOnAction(ev -> DialogoHistorial.mostrar(e, asistencias));
        HBox accCel = new HBox(6, historial, horario, botonEditar(e), botonEliminar(e));
        accCel.setAlignment(Pos.CENTER_RIGHT);   // justify-content:flex-end del prototipo
        fijo(accCel, W_ACC);

        fila.getChildren().addAll(idCel, nomCel, nivCel, susCel, saldo, accCel);
        return fila;
    }

    /** HBox base de una fila/header: gap 12 y alineacion vertical centrada. */
    private HBox filaBase(String clase) {
        HBox h = new HBox(12);
        h.getStyleClass().add(clase);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private Label th(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("th");
        return l;
    }

    private Label celda(String texto, String clase) {
        Label l = new Label(texto);
        l.getStyleClass().add("grid-cell");
        if (clase != null) {
            l.getStyleClass().add(clase);
        }
        return l;
    }

    /** Badge de estado de la suscripcion (o "Sin suscripcion" si no tiene). */
    private Label badge(Suscripcion s) {
        Label badge = new Label();
        badge.getStyleClass().add("badge");
        if (s == null) {
            badge.setText("Sin suscripción");
            badge.getStyleClass().add("badge-neutral");
        } else if (s.getEstado() == EstadoSuscripcion.ACTIVA) {
            badge.setText("Activa");
            badge.getStyleClass().add("badge-activa");
        } else if (s.getEstado() == EstadoSuscripcion.AGOTADA) {
            badge.setText("Agotada");
            badge.getStyleClass().add("badge-agotada");
        } else {
            badge.setText("Cancelada");
            badge.getStyleClass().add("badge-cancelada");
        }
        return badge;
    }

    // Iconos (paths de 24px, estilo Material) escalados dentro del boton 32x32.
    private static final String SVG_LAPIZ =
            "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 "
            + "0-1.41l-2.34-2.34a.9959.9959 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z";
    private static final String SVG_X =
            "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 "
            + "17.59 19 19 17.59 13.41 12z";

    private Button botonEditar(Estudiante e) {
        Button b = botonIcono(SVG_LAPIZ, false);
        b.setOnAction(ev -> editarEstudiante(e));
        return b;
    }

    private Button botonEliminar(Estudiante e) {
        Button b = botonIcono(SVG_X, true);
        b.setOnAction(ev -> eliminarEstudiante(e));
        return b;
    }

    /** Boton-icono cuadrado con un path SVG monocromo (el color lo pone el CSS). */
    private Button botonIcono(String svg, boolean peligro) {
        SVGPath icono = new SVGPath();
        icono.setContent(svg);
        icono.getStyleClass().add("ic");
        icono.setScaleX(0.62);
        icono.setScaleY(0.62);

        Button b = new Button();
        b.setGraphic(icono);
        b.getStyleClass().add("btn-icon");
        if (peligro) {
            b.getStyleClass().add("btn-icon-danger");
        }
        return b;
    }

    /** Fija el ancho de una columna (min = pref = max). */
    private Region fijo(Region n, double w) {
        n.setMinWidth(w);
        n.setPrefWidth(w);
        n.setMaxWidth(w);
        return n;
    }

    /**
     * Marca una columna como flexible. Clave: se fuerza min=pref=0 para que el
     * ancho NO dependa del texto de la celda; asi el HBox reparte el sobrante en
     * partes iguales y header y filas obtienen exactamente la misma "pista" de
     * columna (quedan alineados aunque los textos midan distinto).
     */
    private Region flex(Region n) {
        n.setMinWidth(0);
        n.setPrefWidth(0);
        n.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(n, Priority.ALWAYS);
        return n;
    }

    // ---- Operaciones -------------------------------------------------------

    private void refrescar() {
        String texto = busqueda.getText();
        Estudiante[] lista = (texto == null || texto.isBlank())
                ? servicio.listarTodos()          // recorrido in-orden del BST
                : servicio.buscarPorNombre(texto);  // busqueda por prefijo del BST
        if (filtroPrograma != null) {
            lista = programas.filtrarPorPrograma(lista, filtroPrograma.getId());   // subarbol del programa
        }

        cuerpo.getChildren().clear();
        for (Estudiante e : lista) {
            cuerpo.getChildren().add(construirFila(e));
        }
        if (lista.length == 0) {
            Label vacio = new Label("No hay estudiantes para mostrar.");
            vacio.getStyleClass().add("muted");
            HBox fila = filaBase("grid-row");
            fila.getChildren().add(vacio);
            cuerpo.getChildren().add(fila);
        }
        // Relleno que dibuja las lineas de las filas aun vacias hasta el fondo
        // (efecto "la tabla se ira llenando"); se adapta solo al alto disponible.
        Region relleno = new Region();
        relleno.getStyleClass().add("grid-filler");
        VBox.setVgrow(relleno, Priority.ALWAYS);
        cuerpo.getChildren().add(relleno);

        int total = servicio.cantidad();
        subtitulo.setText("Alta, búsqueda y edición · " + total + " registrados · índice ABB de altura "
                + servicio.indicePorNombre().altura()
                + (filtroPrograma == null ? "" : " · programa «" + filtroPrograma.getNombre() + "»: " + lista.length));
    }

    private void registrarEstudiante() {
        NodoPrograma[] nivelElegido = new NodoPrograma[1];
        Optional<String[]> datosNuevos = dialogoDatos("Registrar alumno", "", "", "", null, nivelElegido);
        datosNuevos.ifPresent(v -> {
            try {
                Estudiante e = servicio.registrar(v[0], v[1], v[2],
                        nivelElegido[0] == null ? null : nivelElegido[0].getId());
                gestor.registrar(new Comando(
                        "Registro de " + e.getId(),
                        () -> servicio.descartar(e)));
                panelProgramas.refrescar();
                refrescar();
            } catch (RepositorioException ex) {
                error("No se pudo registrar el estudiante", ex.getMessage());
            }
        });
    }

    private void editarEstudiante(Estudiante actual) {
        String nombreViejo = actual.getNombre();
        String apellidoViejo = actual.getApellido();
        String telefonoViejo = actual.getTelefono();
        Integer nivelViejo = actual.getNivelId();
        NodoPrograma[] nivelElegido = new NodoPrograma[1];
        Optional<String[]> datosNuevos = dialogoDatos("Editar " + actual.getId(), nombreViejo, apellidoViejo,
                telefonoViejo, nivelViejo, nivelElegido);
        datosNuevos.ifPresent(v -> {
            try {
                servicio.editar(actual.getId(), v[0], v[1], v[2],
                        nivelElegido[0] == null ? null : nivelElegido[0].getId());
                gestor.registrar(new Comando(
                        "Edicion de " + actual.getId(),
                        () -> servicio.editar(actual.getId(), nombreViejo, apellidoViejo, telefonoViejo, nivelViejo)));
                panelProgramas.refrescar();
                refrescar();
            } catch (RepositorioException ex) {
                error("No se pudo editar el estudiante", ex.getMessage());
            }
        });
    }

    private void eliminarEstudiante(Estudiante e) {
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar a " + e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")?",
                ButtonType.YES, ButtonType.NO);
        confirmar.setHeaderText(null);
        confirmar.setTitle("Confirmar eliminacion");
        if (confirmar.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            switch (servicio.eliminar(e.getId())) {
                case NO_EXISTE -> error("No encontrado", "El estudiante ya no existe.");
                case TIENE_SUSCRIPCION_ACTIVA -> error("No se puede eliminar",
                        "El estudiante tiene una suscripcion ACTIVA. Cancelela primero.");
                case TIENE_REGISTROS_ASOCIADOS -> error("No se puede eliminar",
                        e.getNombre() + " " + e.getApellido() + " tiene "
                                + servicio.resumenRegistrosAsociados(e.getId())
                                + ".\nSe conserva para no perder su historial en la academia.");
                case ELIMINADO -> {
                    gestor.registrar(new Comando(
                            "Eliminacion de " + e.getId(),
                            () -> servicio.restaurar(e)));
                    panelProgramas.refrescar();
                    refrescar();
                }
            }
        } catch (RepositorioException ex) {
            error("No se pudo eliminar el estudiante", ex.getMessage());
        }
    }

    // ---- Padron (ABB → archivo de texto) -----------------------------------

    /**
     * Exporta el padron eligiendo el recorrido del ABB. El preorden es el
     * recomendado: al reimportarlo se reconstruye el mismo indice.
     */
    private void exportarPadron() {
        ComboBox<EstudianteService.Recorrido> recorrido = new ComboBox<>();
        recorrido.getItems().addAll(EstudianteService.Recorrido.values());
        recorrido.setValue(EstudianteService.Recorrido.PREORDEN);
        Label ayuda = new Label("Preorden: al reimportarlo reconstruye el MISMO índice (misma forma y altura).\n"
                + "Inorden: listado alfabético para imprimir; reimportarlo degenera el árbol en una lista.\n"
                + "Postorden: cada alumno después de sus subárboles (la raíz queda al final).");
        ayuda.getStyleClass().add("muted");
        VBox contenido = new VBox(10, new HBox(10, new Label("Recorrido:"), recorrido), ayuda);
        contenido.setPadding(new Insets(16));
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Exportar padrón");
        d.setHeaderText("Exportar el padrón de alumnos a un archivo .txt");
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.getDialogPane().setContent(contenido);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Guardar padrón");
        fc.setInitialFileName("padron-" + recorrido.getValue().name().toLowerCase() + ".txt");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Texto", "*.txt"));
        File f = fc.showSaveDialog(getScene() == null ? null : getScene().getWindow());
        if (f == null) {
            return;
        }
        try {
            int n = servicio.exportarPadron(f.toPath(), recorrido.getValue());
            info("Padrón exportado", n + " alumno(s) escritos en " + f.getName()
                    + " en " + recorrido.getValue().name().toLowerCase() + ".");
        } catch (IOException ex) {
            error("No se pudo exportar el padrón", ex.getMessage());
        }
    }

    /** Importa un padron: reconstruye el ABB insertando en el orden del archivo. */
    private void importarPadron() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Importar padrón");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Texto", "*.txt"));
        File f = fc.showOpenDialog(getScene() == null ? null : getScene().getWindow());
        if (f == null) {
            return;
        }
        try {
            EstudianteService.Importacion r = servicio.importarPadron(f.toPath());
            panelProgramas.refrescar();
            refrescar();
            info("Padrón importado", r.leidos() + " alumno(s) leídos; " + r.restaurados()
                    + " restaurado(s) en la base de datos.\nÍndice ABB reconstruido en el orden del archivo: altura "
                    + r.alturaAntes() + " → " + r.alturaDespues() + ".");
        } catch (IOException | RepositorioException ex) {
            error("No se pudo importar el padrón", ex.getMessage());
        }
    }

    private void info(String encabezado, String detalle) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, detalle, ButtonType.OK);
        a.setHeaderText(encabezado);
        a.showAndWait();
    }

    // ---- Auxiliares de UI --------------------------------------------------

    /**
     * Dialogo con los datos del alumno y su nivel; devuelve {nombre, apellido,
     * telefono} o vacio si se cancela. El nivel elegido se deja en
     * {@code nivelElegido[0]} (null = sin nivel). Las opciones del combo son el
     * "Listado de niveles": recorrido INORDEN del arbol de programas.
     */
    private Optional<String[]> dialogoDatos(String titulo, String nombre, String apellido, String telefono,
                                            Integer nivelActual, NodoPrograma[] nivelElegido) {
        Dialog<String[]> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField campoNombre = new TextField(nombre);
        TextField campoApellido = new TextField(apellido);
        TextField campoTelefono = new TextField(telefono);

        GridPane grilla = new GridPane();
        grilla.setHgap(10);
        grilla.setVgap(10);
        grilla.setPadding(new Insets(16));
        grilla.addRow(0, new Label("Nombre:"), campoNombre);
        grilla.addRow(1, new Label("Apellido:"), campoApellido);
        grilla.addRow(2, new Label("Telefono:"), campoTelefono);
        ComboBox<NodoPrograma> campoNivel = new ComboBox<>();
        campoNivel.getItems().add(null);                               // "Sin nivel"
        for (NodoPrograma n : programas.listadoDeNiveles()) {          // inorden
            campoNivel.getItems().add(n);
            if (nivelActual != null && n.getId() == nivelActual) {
                campoNivel.setValue(n);
            }
        }
        campoNivel.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(NodoPrograma n, boolean vacio) {
                super.updateItem(n, vacio);
                setText(n == null ? "Sin nivel" : n.getNombre());
            }
        });
        campoNivel.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(NodoPrograma n, boolean vacio) {
                super.updateItem(n, vacio);
                setText(vacio ? null : n == null ? "Sin nivel" : n.getNombre() + (n.esHoja() ? "" : "  (programa)"));
            }
        });
        campoNivel.setMaxWidth(Double.MAX_VALUE);
        grilla.addRow(3, new Label("Nivel:"), campoNivel);
        dialogo.getDialogPane().setContent(grilla);

        dialogo.setResultConverter(boton -> {
            if (boton == ButtonType.OK) {
                nivelElegido[0] = campoNivel.getValue();
                return new String[]{
                        campoNombre.getText().trim(),
                        campoApellido.getText().trim(),
                        campoTelefono.getText().trim()};
            }
            return null;
        });
        return dialogo.showAndWait();
    }

    private void error(String encabezado, String detalle) {
        Alert a = new Alert(Alert.AlertType.ERROR, detalle, ButtonType.OK);
        a.setTitle("Error");
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
