package com.yaku.ui;

import com.yaku.estructuras.ArbolProgramas;
import com.yaku.estructuras.NodoPrograma;
import com.yaku.repository.RepositorioException;
import com.yaku.service.ProgramaService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Panel lateral "Programas" de la pantalla Estudiantes, sobre el
 * {@link ArbolProgramas} de {@link ProgramaService}.
 *
 * <ul>
 *   <li>El {@link TreeView} se arma recorriendo el arbol binario (cada nodo con
 *       su total de alumnos, calculado en POSTORDEN). Al seleccionar un nodo
 *       se filtran los alumnos de ese programa y de todo su subarbol.</li>
 *   <li>"Reporte (preorden)": estructura academica indentada.</li>
 *   <li>"Conteo (postorden)": tabla de alumnos directos y totales por programa.</li>
 *   <li>"+ Subnivel": cuelga un hijo en un lado libre del nodo seleccionado.</li>
 *   <li>"Eliminar nivel": solo hojas sin alumnos.</li>
 * </ul>
 */
public class ProgramasPanel extends VBox {

    private final ProgramaService programas;
    private final Consumer<NodoPrograma> alSeleccionar;
    private final Runnable alCambiarArbol;
    private final TreeView<NodoPrograma> vista = new TreeView<>();
    private ArbolProgramas.ConteoPrograma[] conteo = new ArbolProgramas.ConteoPrograma[0];

    /**
     * @param alSeleccionar recibe el nodo elegido (null = todos los alumnos).
     * @param alCambiarArbol se ejecuta al agregar o eliminar un nivel.
     */
    public ProgramasPanel(ProgramaService programas, Consumer<NodoPrograma> alSeleccionar, Runnable alCambiarArbol) {
        this.programas = programas;
        this.alSeleccionar = alSeleccionar;
        this.alCambiarArbol = alCambiarArbol;

        Label titulo = new Label("Programas");
        titulo.getStyleClass().add("card-title");
        Label tag = new Label("Árbol binario");
        tag.getStyleClass().add("estructura-tag");
        HBox cab = new HBox(8, titulo, tag);
        cab.setAlignment(Pos.CENTER_LEFT);

        Label ayuda = new Label("Elige un programa para ver sus alumnos y los de sus subniveles.");
        ayuda.getStyleClass().add("muted");
        ayuda.setWrapText(true);

        vista.setShowRoot(true);
        vista.setPrefHeight(300);
        vista.setCellFactory(tv -> new javafx.scene.control.TreeCell<>() {
            @Override
            protected void updateItem(NodoPrograma n, boolean vacio) {
                super.updateItem(n, vacio);
                setText(vacio || n == null ? null : n.getNombre() + "  (" + totalDe(n) + ")");
            }
        });
        vista.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) ->
                alSeleccionar.accept(nv == null ? null : nv.getValue()));
        VBox.setVgrow(vista, Priority.ALWAYS);

        Button todos = TablaGrid.botonPill("Ver todos", false);
        todos.setOnAction(e -> vista.getSelectionModel().clearSelection());
        Button reporte = TablaGrid.botonPill("Reporte (preorden)", false);
        reporte.setOnAction(e -> mostrarReporte());
        Button conteoBtn = TablaGrid.botonPill("Conteo (postorden)", false);
        conteoBtn.setOnAction(e -> mostrarConteo());
        Button agregar = TablaGrid.botonPill("+ Subnivel", false);
        agregar.setOnAction(e -> agregarSubnivel());
        Button eliminar = TablaGrid.botonPill("Eliminar nivel", false);
        eliminar.setOnAction(e -> eliminarNivel());

        for (Button b : new Button[]{todos, reporte, conteoBtn, agregar, eliminar}) {
            b.setMaxWidth(Double.MAX_VALUE);
        }
        HBox.setHgrow(agregar, Priority.ALWAYS);
        HBox.setHgrow(eliminar, Priority.ALWAYS);
        HBox edicion = new HBox(6, agregar, eliminar);
        getChildren().addAll(cab, ayuda, vista, todos, reporte, conteoBtn, edicion);
        setSpacing(10);
        setPadding(new Insets(16));
        getStyleClass().add("panel");
        setPrefWidth(260);
        setMinWidth(260);
        refrescar();
    }

    /** Vuelve a contar (postorden) y a armar el TreeView desde el arbol binario. */
    public final void refrescar() {
        conteo = programas.conteoPorPrograma();
        NodoPrograma raiz = programas.arbol().getRaiz();
        vista.setRoot(raiz == null ? null : construirItem(raiz));
    }

    /** Recorrido en preorden del arbol binario que crea un TreeItem por nodo. */
    private TreeItem<NodoPrograma> construirItem(NodoPrograma n) {
        TreeItem<NodoPrograma> item = new TreeItem<>(n);
        item.setExpanded(true);
        if (n.getIzquierdo() != null) {
            item.getChildren().add(construirItem(n.getIzquierdo()));
        }
        if (n.getDerecho() != null) {
            item.getChildren().add(construirItem(n.getDerecho()));
        }
        return item;
    }

    /** Total del subarbol de un nodo (busqueda secuencial en el conteo postorden). */
    private int totalDe(NodoPrograma n) {
        for (ArbolProgramas.ConteoPrograma c : conteo) {
            if (c.nodo().getId() == n.getId()) {
                return c.total();
            }
        }
        return 0;
    }

    private NodoPrograma seleccionado() {
        TreeItem<NodoPrograma> it = vista.getSelectionModel().getSelectedItem();
        return it == null ? null : it.getValue();
    }

    // ---- Reportes ----------------------------------------------------------

    private void mostrarReporte() {
        String[] lineas = programas.reporteEstructura();
        StringBuilder sb = new StringBuilder();
        for (String l : lineas) {
            sb.append(l).append('\n');
        }
        TextArea area = new TextArea(sb.toString());
        area.setEditable(false);
        area.setStyle("-fx-font-family:'monospace'; -fx-font-size:13px;");
        area.setPrefSize(460, 300);
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Reporte de estructura académica");
        d.setHeaderText("Recorrido en preorden: cada programa aparece antes que sus subniveles.");
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        d.getDialogPane().setContent(area);
        d.showAndWait();
    }

    private void mostrarConteo() {
        ArbolProgramas.ConteoPrograma[] filas = programas.conteoPorPrograma();
        TablaGrid tabla = new TablaGrid(new TablaGrid.Columna[]{
                new TablaGrid.Columna("#", 40, false),
                new TablaGrid.Columna("PROGRAMA", 0, false),
                new TablaGrid.Columna("DIRECTOS", 90, true),
                new TablaGrid.Columna("TOTAL (SUBÁRBOL)", 140, true)}, "Sin programas.");
        Node[][] celdas = new Node[filas.length][];
        for (int i = 0; i < filas.length; i++) {
            ArbolProgramas.ConteoPrograma c = filas[i];
            Label nombre = TablaGrid.celda("  ".repeat(c.profundidad()) + c.nodo().getNombre(), null);
            if (c.nodo().esHoja()) {
                nombre.setStyle("-fx-text-fill:#5a6b70;");
            } else {
                nombre.setStyle("-fx-font-weight:600;");
            }
            celdas[i] = new Node[]{TablaGrid.celda(String.valueOf(i + 1), "cell-mono"), nombre,
                    TablaGrid.celda(String.valueOf(c.directos()), "cell-mono"),
                    TablaGrid.celda(String.valueOf(c.total()), "cell-mono")};
        }
        tabla.mostrar(celdas);
        tabla.setPrefWidth(520);
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Conteo de alumnos por programa");
        d.setHeaderText("Recorrido en postorden: cada programa suma los alumnos de sus subniveles,\n"
                + "que ya fueron contados antes que él.");
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        d.getDialogPane().setContent(tabla);
        d.showAndWait();
    }

    // ---- Edicion del arbol -------------------------------------------------

    private void agregarSubnivel() {
        NodoPrograma padre = seleccionado();
        if (padre == null) {
            aviso("Elige el programa", "Selecciona en el árbol el programa del que colgará el subnivel.");
            return;
        }
        ComboBox<ArbolProgramas.Lado> lado = new ComboBox<>();
        for (ArbolProgramas.Lado l : ArbolProgramas.Lado.values()) {
            if (programas.arbol().ladoLibre(padre.getId(), l)) {
                lado.getItems().add(l);
            }
        }
        if (lado.getItems().isEmpty()) {
            aviso("Sin espacio", "«" + padre.getNombre() + "» ya tiene sus dos subniveles (izquierdo y derecho): "
                    + "en un árbol binario cada nodo admite como máximo dos hijos.");
            return;
        }
        lado.setValue(lado.getItems().get(0));
        TextField nombre = new TextField();
        nombre.setPromptText("Nombre del subnivel");
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        g.setPadding(new Insets(16));
        g.addRow(0, new Label("Nombre:"), nombre);
        g.addRow(1, new Label("Lado:"), lado);
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Agregar subnivel");
        d.setHeaderText("Nuevo subnivel de «" + padre.getNombre() + "»");
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.getDialogPane().setContent(g);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        if (nombre.getText().isBlank()) {
            aviso("Falta el nombre", "Escribe el nombre del subnivel.");
            return;
        }
        try {
            switch (programas.agregarSubnivel(padre.getId(), nombre.getText(), lado.getValue())) {
                case HECHO -> cambio();
                case NOMBRE_REPETIDO -> aviso("Nombre repetido", "Ya existe un programa llamado «" + nombre.getText().trim() + "».");
                case LADO_OCUPADO -> aviso("Lado ocupado", "Ese lado ya tiene un subnivel.");
                default -> aviso("No se pudo agregar", "El programa ya no existe.");
            }
        } catch (RepositorioException ex) {
            aviso("No se pudo agregar", ex.getMessage());
        }
    }

    private void eliminarNivel() {
        NodoPrograma n = seleccionado();
        if (n == null) {
            aviso("Elige el nivel", "Selecciona en el árbol el nivel a eliminar.");
            return;
        }
        try {
            switch (programas.eliminarNivel(n.getId())) {
                case HECHO -> cambio();
                case ES_RAIZ -> aviso("No se puede eliminar", "El Programa General es la raíz del árbol.");
                case NO_ES_HOJA -> aviso("No se puede eliminar",
                        "«" + n.getNombre() + "» tiene subniveles. Solo se eliminan niveles sin subniveles (hojas).");
                case TIENE_ALUMNOS -> aviso("No se puede eliminar",
                        "«" + n.getNombre() + "» tiene alumnos inscritos. Cámbialos de nivel primero.");
                default -> aviso("No se puede eliminar", "El nivel ya no existe.");
            }
        } catch (RepositorioException ex) {
            aviso("No se pudo eliminar", ex.getMessage());
        }
    }

    private void cambio() {
        refrescar();
        alSeleccionar.accept(null);
        alCambiarArbol.run();
    }

    private void aviso(String encabezado, String detalle) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, detalle, ButtonType.OK);
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
