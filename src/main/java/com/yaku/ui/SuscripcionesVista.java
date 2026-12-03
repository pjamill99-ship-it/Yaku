package com.yaku.ui;

import com.yaku.estructuras.CatalogoPaquetes;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Estudiante;
import com.yaku.model.Paquete;
import com.yaku.model.Suscripcion;
import com.yaku.service.EstudianteService;
import com.yaku.service.SuscripcionService;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * Modulo de suscripciones (rediseno Claude Design).
 *
 * Muestra el catalogo de paquetes de clases (arreglo propio
 * {@link CatalogoPaquetes}, administrable desde "Gestionar catalogo") y la
 * tabla de suscripciones con sus estados y saldos. Reutiliza {@link TablaGrid} para la tabla. Las acciones son
 * abonar clases (crea o recarga la suscripcion) y cancelar. Segun el modelo del
 * producto, abonar/cancelar NO son deshacibles.
 */
public class SuscripcionesVista extends VBox {

    private static final Locale ES_PE = new Locale("es", "PE");
    private static final DateTimeFormatter FMT_FECHA =
            DateTimeFormatter.ofPattern("d MMM yyyy", ES_PE);

    private final EstudianteService estudiantes;
    private final SuscripcionService suscripciones;

    /** Contenedor de las tarjetas del catalogo (se reconstruye al gestionar el catalogo). */
    private final HBox filaCatalogo = new HBox(14);

    private final TablaGrid tabla = new TablaGrid(new TablaGrid.Columna[]{
            new TablaGrid.Columna("ALUMNO", 0, false),
            new TablaGrid.Columna("ESTADO", 140, false),
            new TablaGrid.Columna("CLASES", 120, true),
            new TablaGrid.Columna("INICIO", 130, false),
            new TablaGrid.Columna("ACCIONES", 210, true)},
            "Aún no hay suscripciones. Usa \"Abonar clases\" para crear una.");

    public SuscripcionesVista(EstudianteService estudiantes, SuscripcionService suscripciones) {
        this.estudiantes = estudiantes;
        this.suscripciones = suscripciones;

        setSpacing(0);
        HBox encabezado = construirEncabezado();
        construirCatalogo();
        getChildren().addAll(encabezado, filaCatalogo, tabla);
        VBox.setMargin(encabezado, new Insets(0, 0, 20, 0));
        VBox.setMargin(filaCatalogo, new Insets(0, 0, 18, 0));
        VBox.setVgrow(tabla, Priority.ALWAYS);

        refrescar();
    }

    // ---- Encabezado --------------------------------------------------------

    private HBox construirEncabezado() {
        Label titulo = new Label("Suscripciones");
        titulo.getStyleClass().add("h1");
        Label sub = new Label("Paquetes de clases prepagadas y estados");
        sub.getStyleClass().add("subtitle");
        VBox textos = new VBox(5, titulo, sub);

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);

        // Busqueda por N.º de suscripcion: se resuelve en el arbol AVL del servicio.
        TextField campoId = new TextField();
        campoId.setPromptText("N.º suscripción");
        campoId.setPrefWidth(130);
        Button buscarId = new Button("Buscar");
        buscarId.getStyleClass().add("btn-secondary");
        buscarId.setOnAction(e -> buscarPorId(campoId.getText()));
        campoId.setOnAction(e -> buscarPorId(campoId.getText()));

        Button gestionar = new Button("Gestionar catálogo");
        gestionar.getStyleClass().add("btn-secondary");
        gestionar.setOnAction(e -> gestionarCatalogo());

        Button abonar = new Button("Abonar clases");
        abonar.getStyleClass().add("btn-primary");
        abonar.setOnAction(e -> abonarClases(null));

        HBox fila = new HBox(10, textos, esp, campoId, buscarId, gestionar, abonar);
        fila.setAlignment(Pos.BOTTOM_LEFT);
        return fila;
    }

    // ---- Catalogo de paquetes ---------------------------------------------

    /** Pinta una tarjeta por paquete recorriendo el arreglo del catalogo. */
    private void construirCatalogo() {
        HBox fila = filaCatalogo;
        fila.getChildren().clear();
        CatalogoPaquetes catalogo = suscripciones.catalogo();
        Paquete[] paquetes = catalogo.recorrer();
        int mejor = catalogo.indiceMejorPrecio();
        for (int i = 0; i < paquetes.length; i++) {
            Paquete p = paquetes[i];
            fila.getChildren().add(tarjetaPaquete(
                    p.nombre() + (i == mejor ? "  ★" : ""),
                    p.clases() + " clases",
                    String.format("S/ %.0f", p.precio()),
                    String.format(ES_PE, "S/ %.2f / clase", CatalogoPaquetes.precioPorClase(p))));
        }
        fila.getChildren().add(tarjetaPaquete(
                "Personalizado",
                "Elige la cantidad",
                String.format("S/ %.2f", Paquete.PRECIO_POR_CLASE),
                "por clase"));
        for (Node card : fila.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS);
            ((Region) card).setMaxWidth(Double.MAX_VALUE);
        }
    }

    private Region tarjetaPaquete(String nombre, String detalle, String precio, String porClase) {
        Label lNombre = new Label(nombre);
        lNombre.getStyleClass().add("pkg-nombre");
        Label lDetalle = new Label(detalle);
        lDetalle.getStyleClass().add("pkg-detalle");
        VBox izq = new VBox(2, lNombre, lDetalle);

        Label lPrecio = new Label(precio);
        lPrecio.getStyleClass().add("pkg-precio");
        Label lPorClase = new Label(porClase);
        lPorClase.getStyleClass().add("pkg-porclase");
        VBox der = new VBox(0, lPrecio, lPorClase);
        der.setAlignment(Pos.CENTER_RIGHT);

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);

        HBox card = new HBox(izq, esp, der);
        card.getStyleClass().add("pkg-card");
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    // ---- Tabla -------------------------------------------------------------

    /**
     * Las filas salen ya ordenadas por apellido y nombre porque se recorre el
     * ABB de estudiantes en inorden (no se ordena con Comparator). Se hacen dos
     * pasadas: una cuenta los alumnos con suscripcion y la otra arma las filas.
     */
    private void refrescar() {
        Estudiante[] ordenados = estudiantes.listarTodos();
        Suscripcion[] susc = new Suscripcion[ordenados.length];
        int conSuscripcion = 0;
        for (int i = 0; i < ordenados.length; i++) {
            susc[i] = suscripciones.obtenerSuscripcion(ordenados[i].getId());
            if (susc[i] != null) {
                conSuscripcion++;
            }
        }
        Node[][] celdas = new Node[conSuscripcion][];
        int k = 0;
        for (int i = 0; i < ordenados.length; i++) {
            if (susc[i] != null) {
                celdas[k++] = construirFila(ordenados[i], susc[i]);
            }
        }
        tabla.mostrar(celdas);
    }

    private Node[] construirFila(Estudiante e, Suscripcion s) {
        // Alumno: nombre + id (dos lineas)
        Label nombre = new Label(e.getNombre() + " " + e.getApellido());
        nombre.getStyleClass().add("grid-cell");
        nombre.setStyle("-fx-font-weight:500;");
        Label id = new Label(e.getId());
        id.getStyleClass().add("cell-id");
        id.setStyle("-fx-font-size:12px;");
        VBox alumno = new VBox(1, nombre, id);

        Label clases = TablaGrid.celda(String.valueOf(s.getClasesRestantes()), "cell-mono");
        if (s.getEstado() != EstadoSuscripcion.CANCELADA
                && s.getClasesRestantes() <= SuscripcionService.UMBRAL_SALDO_BAJO) {
            clases.setStyle("-fx-text-fill:#a8722a;");   // saldo bajo: ambar
        }

        Label inicio = TablaGrid.celda(s.getFechaInicio().format(FMT_FECHA), "cell-mono");
        inicio.setStyle("-fx-font-size:12.5px; -fx-text-fill:#5a6b70;");

        Button abonar = TablaGrid.botonPill("Abonar", true);
        abonar.setOnAction(ev -> abonarClases(e));
        Button cancelar = TablaGrid.botonPill("Cancelar", false);
        cancelar.setDisable(!suscripciones.puedeCancelarse(s));   // arista X -> CANCELADA del grafo
        cancelar.setOnAction(ev -> cancelarSuscripcion(e));
        HBox acciones = new HBox(7, abonar, cancelar);
        acciones.setAlignment(Pos.CENTER_RIGHT);

        return new Node[]{alumno, TablaGrid.badge(s), clases, inicio, acciones};
    }

    // ---- Acciones ----------------------------------------------------------

    /** Abre el dialogo de abono y aplica el abono. Si {@code fijo} no es null, el alumno viene dado. */
    private void abonarClases(Estudiante fijo) {
        Estudiante[] alumnos = estudiantes.listarTodos();
        if (fijo == null && alumnos.length == 0) {
            error("Sin alumnos", "Primero registra un alumno en la pestaña Estudiantes.");
            return;
        }

        ComboBox<Estudiante> comboAlumno = new ComboBox<>(FXCollections.observableArrayList(alumnos));
        comboAlumno.setConverter(new StringConverter<>() {
            @Override public String toString(Estudiante e) {
                return e == null ? "" : e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")";
            }
            @Override public Estudiante fromString(String s) { return null; }
        });
        comboAlumno.setMaxWidth(Double.MAX_VALUE);
        if (fijo != null) {
            comboAlumno.getSelectionModel().select(fijo);
            comboAlumno.setDisable(true);
        }

        Paquete[] estandar = suscripciones.catalogo().recorrer();
        ComboBox<String> comboPaquete = new ComboBox<>();
        for (Paquete p : estandar) {
            comboPaquete.getItems().add(
                    p.nombre() + " — " + p.clases() + " clases (S/ " + String.format("%.0f", p.precio()) + ")");
        }
        comboPaquete.getItems().add("Personalizado…");
        comboPaquete.getSelectionModel().selectFirst();
        comboPaquete.setMaxWidth(Double.MAX_VALUE);

        TextField campoClases = new TextField();
        campoClases.setPromptText("N.º de clases");
        campoClases.setDisable(true);
        comboPaquete.valueProperty().addListener((o, ov, nv) ->
                campoClases.setDisable(comboPaquete.getSelectionModel().getSelectedIndex() != estandar.length));

        GridPane grilla = new GridPane();
        grilla.setHgap(10);
        grilla.setVgap(10);
        grilla.setPadding(new Insets(16));
        grilla.addRow(0, new Label("Alumno:"), comboAlumno);
        grilla.addRow(1, new Label("Paquete:"), comboPaquete);
        grilla.addRow(2, new Label("Clases:"), campoClases);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Abonar clases");
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialogo.getDialogPane().setContent(grilla);

        if (dialogo.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        Estudiante alumno = comboAlumno.getValue();
        if (alumno == null) {
            error("Falta el alumno", "Selecciona un alumno.");
            return;
        }

        int idx = comboPaquete.getSelectionModel().getSelectedIndex();
        int clases;
        if (idx >= 0 && idx < estandar.length) {
            clases = estandar[idx].clases();
        } else {
            try {
                clases = Integer.parseInt(campoClases.getText().trim());
            } catch (NumberFormatException ex) {
                error("Cantidad inválida", "Ingresa un número de clases válido.");
                return;
            }
            if (clases <= 0) {
                error("Cantidad inválida", "El número de clases debe ser mayor que 0.");
                return;
            }
        }
        suscripciones.abonar(alumno.getId(), clases);
        refrescar();
    }

    /** Muestra la suscripcion con ese id, buscandola en el AVL (O(log n)). */
    private void buscarPorId(String texto) {
        int id;
        try {
            id = Integer.parseInt(texto.trim());
        } catch (NumberFormatException ex) {
            error("Dato inválido", "Ingresa el número (id) de la suscripción.");
            return;
        }
        Suscripcion s = suscripciones.buscarPorId(id);
        if (s == null) {
            info("Búsqueda en el árbol AVL", "No existe la suscripción N.º " + id + ".");
            return;
        }
        Estudiante e = estudiantes.buscarPorId(s.getEstudianteId());
        String alumno = e == null ? s.getEstudianteId()
                : e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")";
        info("Suscripción N.º " + id,
                "Alumno: " + alumno
                        + "\nEstado: " + s.getEstado()
                        + "\nClases restantes: " + s.getClasesRestantes()
                        + "\nInicio: " + s.getFechaInicio().format(FMT_FECHA)
                        + "\n\n(Encontrada en el índice AVL por id.)");
    }

    // ---- Gestion del catalogo (arreglo CatalogoPaquetes) -------------------

    /**
     * Dialogo de administracion del catalogo: tabla con los paquetes del
     * arreglo y botones que invocan sus operaciones (insertar, actualizar,
     * eliminar con desplazamiento, busqueda secuencial por clases, ordenamiento
     * por precio por clase y fusion con las promociones de temporada).
     */
    private void gestionarCatalogo() {
        CatalogoPaquetes catalogo = suscripciones.catalogo();

        TableView<Paquete> tablaPaq = new TableView<>();
        tablaPaq.setPrefSize(620, 320);
        TableColumn<Paquete, Object> cNum = new TableColumn<>("#");
        cNum.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                tablaPaq.getItems().indexOf(c.getValue())));
        cNum.setPrefWidth(40);
        TableColumn<Paquete, Object> cNombre = new TableColumn<>("Nombre");
        cNombre.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().nombre()));
        cNombre.setPrefWidth(200);
        TableColumn<Paquete, Object> cClases = new TableColumn<>("Clases");
        cClases.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().clases()));
        TableColumn<Paquete, Object> cPrecio = new TableColumn<>("Precio (S/)");
        cPrecio.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                String.format(ES_PE, "%.2f", c.getValue().precio())));
        cPrecio.setPrefWidth(110);
        TableColumn<Paquete, Object> cPorClase = new TableColumn<>("S/ por clase");
        cPorClase.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(
                String.format(ES_PE, "%.2f", CatalogoPaquetes.precioPorClase(c.getValue()))));
        cPorClase.setPrefWidth(110);
        tablaPaq.getColumns().add(cNum);
        tablaPaq.getColumns().add(cNombre);
        tablaPaq.getColumns().add(cClases);
        tablaPaq.getColumns().add(cPrecio);
        tablaPaq.getColumns().add(cPorClase);
        tablaPaq.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Label estado = new Label();
        estado.getStyleClass().add("muted");
        Runnable recargar = () -> {
            tablaPaq.setItems(FXCollections.observableArrayList(suscripciones.catalogo().recorrer()));
            CatalogoPaquetes c = suscripciones.catalogo();
            estado.setText("Ocupación del arreglo: " + c.tamanio() + " / " + c.capacidad());
        };
        recargar.run();

        Button agregar = new Button("Agregar");
        agregar.getStyleClass().add("btn-primary");
        agregar.setOnAction(e -> dialogoPaquete("Agregar paquete", null).ifPresent(p -> {
            if (suscripciones.catalogo().buscarPorNombre(p.nombre()) != -1) {
                error("Nombre repetido", "Ya existe un paquete llamado \"" + p.nombre() + "\".");
            } else if (!suscripciones.catalogo().insertar(p)) {
                error("Catálogo lleno", "El arreglo alcanzó su capacidad máxima ("
                        + suscripciones.catalogo().capacidad() + " paquetes).");
            }
            recargar.run();
        }));

        Button editar = new Button("Editar");
        editar.getStyleClass().add("btn-secondary");
        editar.setOnAction(e -> {
            int i = tablaPaq.getSelectionModel().getSelectedIndex();
            if (i < 0) {
                error("Sin selección", "Selecciona el paquete que deseas editar.");
                return;
            }
            dialogoPaquete("Editar paquete", suscripciones.catalogo().obtener(i)).ifPresent(p -> {
                int repetido = suscripciones.catalogo().buscarPorNombre(p.nombre());
                if (repetido != -1 && repetido != i) {
                    error("Nombre repetido", "Ya existe otro paquete con ese nombre.");
                } else {
                    suscripciones.catalogo().actualizar(i, p);
                }
                recargar.run();
            });
        });

        Button eliminar = new Button("Eliminar");
        eliminar.getStyleClass().add("btn-secondary");
        eliminar.setOnAction(e -> {
            int i = tablaPaq.getSelectionModel().getSelectedIndex();
            if (i < 0) {
                error("Sin selección", "Selecciona el paquete que deseas eliminar.");
                return;
            }
            suscripciones.catalogo().eliminar(i);
            recargar.run();
        });

        Button ordenar = new Button("Ordenar por S/ por clase");
        ordenar.getStyleClass().add("btn-secondary");
        ordenar.setOnAction(e -> {
            suscripciones.catalogo().ordenarPorPrecioPorClase();
            recargar.run();
        });

        Button fusionar = new Button("Importar promociones");
        fusionar.getStyleClass().add("btn-secondary");
        fusionar.setOnAction(e -> {
            int nuevos = suscripciones.importarPromociones();
            recargar.run();
            info("Catálogos fusionados", nuevos == 0
                    ? "Las promociones ya estaban en el catálogo."
                    : "Se agregaron " + nuevos + " paquete(s) de temporada sin duplicar nombres.");
        });

        TextField campoBuscar = new TextField();
        campoBuscar.setPromptText("N.º de clases");
        campoBuscar.setPrefWidth(110);
        Button buscar = new Button("Buscar");
        buscar.getStyleClass().add("btn-secondary");
        buscar.setOnAction(e -> {
            int clases;
            try {
                clases = Integer.parseInt(campoBuscar.getText().trim());
            } catch (NumberFormatException ex) {
                error("Dato inválido", "Ingresa un número de clases.");
                return;
            }
            int i = suscripciones.catalogo().buscarPorClases(clases);
            if (i == -1) {
                tablaPaq.getSelectionModel().clearSelection();
                estado.setText("Búsqueda secuencial: no hay paquete de " + clases + " clases.");
            } else {
                tablaPaq.getSelectionModel().select(i);
                estado.setText("Búsqueda secuencial: encontrado en la posición " + i + ".");
            }
        });

        HBox botones = new HBox(8, agregar, editar, eliminar, ordenar, fusionar);
        HBox busqueda = new HBox(8, new Label("Buscar por clases:"), campoBuscar, buscar);
        busqueda.setAlignment(Pos.CENTER_LEFT);
        VBox contenido = new VBox(10, tablaPaq, botones, busqueda, estado);
        contenido.setPadding(new Insets(14));

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Gestionar catálogo de paquetes");
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.showAndWait();
        construirCatalogo();
    }

    /** Dialogo con nombre/clases/precio; devuelve el paquete validado o vacio si se cancela. */
    private Optional<Paquete> dialogoPaquete(String titulo, Paquete actual) {
        TextField nombre = new TextField(actual == null ? "" : actual.nombre());
        TextField clases = new TextField(actual == null ? "" : String.valueOf(actual.clases()));
        TextField precio = new TextField(actual == null ? "" : String.valueOf(actual.precio()));
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        g.setPadding(new Insets(16));
        g.addRow(0, new Label("Nombre:"), nombre);
        g.addRow(1, new Label("Clases:"), clases);
        g.addRow(2, new Label("Precio (S/):"), precio);

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(titulo);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.getDialogPane().setContent(g);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return Optional.empty();
        }
        try {
            String n = nombre.getText().trim();
            int c = Integer.parseInt(clases.getText().trim());
            double p = Double.parseDouble(precio.getText().trim().replace(',', '.'));
            if (n.isEmpty() || c <= 0 || p < 0) {
                throw new NumberFormatException();
            }
            return Optional.of(new Paquete(n, c, p));
        } catch (NumberFormatException ex) {
            error("Datos inválidos", "Ingresa un nombre, clases > 0 y un precio válido.");
            return Optional.empty();
        }
    }

    private void info(String encabezado, String detalle) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, detalle, ButtonType.OK);
        a.setTitle("Información");
        a.setHeaderText(encabezado);
        a.showAndWait();
    }

    private void cancelarSuscripcion(Estudiante e) {
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Cancelar la suscripción de " + e.getNombre() + " " + e.getApellido()
                        + "? Se anulará su saldo de clases.",
                ButtonType.YES, ButtonType.NO);
        confirmar.setHeaderText(null);
        confirmar.setTitle("Confirmar cancelación");
        if (confirmar.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        switch (suscripciones.cancelar(e.getId())) {
            case NO_EXISTE -> error("Sin suscripción", "El alumno no tiene una suscripción.");
            case YA_CANCELADA -> error("Ya cancelada", "La suscripción ya estaba cancelada.");
            case CANCELADA -> refrescar();
        }
    }

    private void error(String encabezado, String detalle) {
        Alert a = new Alert(Alert.AlertType.ERROR, detalle, ButtonType.OK);
        a.setTitle("Error");
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
