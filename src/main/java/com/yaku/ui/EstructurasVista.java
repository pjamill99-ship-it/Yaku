package com.yaku.ui;

import com.yaku.estructuras.ArbolAVLSuscripciones;
import com.yaku.estructuras.ArbolBinarioBusqueda;
import com.yaku.estructuras.ArbolProgramas;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Estudiante;
import com.yaku.service.EstudianteService;
import com.yaku.service.MaquinaEstadosSuscripcion;
import com.yaku.service.ProgramaService;
import com.yaku.service.SuscripcionService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Pestana "Estructuras": muestra graficamente las estructuras no lineales de
 * Yaku y permite ejecutar sus operaciones y recorridos.
 *
 * <ul>
 *   <li>Arbol binario de programas y niveles ({@link ArbolProgramas}).</li>
 *   <li>Arbol binario de busqueda de estudiantes ({@link ArbolBinarioBusqueda}).</li>
 *   <li>Demo del arbol AVL ({@link ArbolAVLSuscripciones}) con el factor de
 *       equilibrio de cada nodo y el registro de rotaciones, y el indice AVL
 *       real de suscripciones.</li>
 *   <li>Grafo dirigido de estados de suscripcion (adyacencia y BFS).</li>
 * </ul>
 */
public class EstructurasVista extends VBox {

    private final ProgramaService programas;
    private final SuscripcionService suscripciones;
    private final EstudianteService estudiantes;

    // --- Arbol de programas
    private final StackPane lienzoProgramas = new StackPane();
    private final Label datosProgramas = new Label();
    private final Label salidaProgramas = new Label();
    private String resaltadoPrograma;

    // --- Demo AVL
    private final ArbolAVLSuscripciones avlDemo = new ArbolAVLSuscripciones();
    private final StackPane lienzoAvl = new StackPane();
    private final Label datosAvl = new Label();
    private final Label salidaAvl = new Label();
    private final Label logAvl = new Label();
    private String resaltadoAvl;

    public EstructurasVista(ProgramaService programas, SuscripcionService suscripciones,
                            EstudianteService estudiantes) {
        this.programas = programas;
        this.suscripciones = suscripciones;
        this.estudiantes = estudiantes;

        setSpacing(18);
        Label titulo = new Label("Estructuras");
        titulo.getStyleClass().add("h1");
        Label sub = new Label("Árboles y grafo implementados con nodos propios · recorridos y operaciones");
        sub.getStyleClass().add("subtitle");
        VBox encabezado = new VBox(5, titulo, sub);
        VBox.setMargin(encabezado, new Insets(0, 0, 2, 0));

        getChildren().addAll(encabezado, seccionProgramas(), seccionAbb(), seccionAvlDemo(),
                seccionAvlReal(), seccionGrafo());
    }

    // ---- Utilidades de maquetacion compartidas por las secciones -----------

    /** Cabecera de seccion: titulo, etiqueta con la estructura y un texto a la derecha. */
    static HBox cabecera(String titulo, String estructura, Label derecha) {
        Label t = new Label(titulo);
        t.getStyleClass().add("card-title");
        Label tag = new Label(estructura);
        tag.getStyleClass().add("estructura-tag");
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox h = derecha == null ? new HBox(10, t, tag) : new HBox(10, t, tag, esp, derecha);
        if (derecha != null) {
            derecha.getStyleClass().add("muted");
        }
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    /** Envuelve un dibujo en un ScrollPane horizontal para arboles anchos. */
    static ScrollPane desplazable(Node contenido) {
        ScrollPane sp = new ScrollPane(contenido);
        sp.setFitToHeight(true);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return sp;
    }

    static Label salida() {
        Label l = new Label("Elige un recorrido para ver el orden de visita.");
        l.getStyleClass().add("salida-recorrido");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    static Button boton(String texto, boolean primario) {
        Button b = new Button(texto);
        b.getStyleClass().add(primario ? "btn-primary" : "btn-secondary");
        return b;
    }

    /** "A → B → C" (o "(vacío)") a partir de un arreglo de etiquetas. */
    static String unir(String[] elementos) {
        if (elementos.length == 0) {
            return "(vacío)";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < elementos.length; i++) {
            sb.append(i == 0 ? "" : "  →  ").append(elementos[i]);
        }
        return sb.toString();
    }

    static void alerta(Alert.AlertType tipo, String encabezado, String detalle) {
        Alert a = new Alert(tipo, detalle, ButtonType.OK);
        a.setHeaderText(encabezado);
        a.showAndWait();
    }

    // ---- Arbol de programas ------------------------------------------------

    private VBox seccionProgramas() {
        Label ayuda = new Label("Árbol binario (máximo 2 hijos por nodo) con los programas y niveles "
                + "de la academia. La posición izquierda/derecha la elige quien inserta.");
        ayuda.getStyleClass().add("muted");
        ayuda.setWrapText(true);

        Button pre = boton("Preorden", true);
        Button in = boton("Inorden", true);
        Button post = boton("Postorden", true);
        pre.setOnAction(e -> salidaProgramas.setText("Preorden (raíz, izq, der):\n"
                + unir(programas.arbol().preorden())));
        in.setOnAction(e -> salidaProgramas.setText("Inorden (izq, raíz, der):\n"
                + unir(programas.arbol().inorden())));
        post.setOnAction(e -> salidaProgramas.setText("Postorden (izq, der, raíz):\n"
                + unir(programas.arbol().postorden())));
        HBox recorridos = new HBox(8, pre, in, post);

        TextField padre = new TextField();
        padre.setPromptText("Padre (p. ej. Adultos)");
        TextField hijo = new TextField();
        hijo.setPromptText("Nuevo nivel");
        ComboBox<ArbolProgramas.Lado> lado = new ComboBox<>();
        lado.getItems().addAll(ArbolProgramas.Lado.values());
        lado.setValue(ArbolProgramas.Lado.IZQUIERDO);
        Button insertar = boton("Insertar", false);
        insertar.setOnAction(e -> {
            String h = hijo.getText().trim();
            if (h.isEmpty()) {
                alerta(Alert.AlertType.WARNING, "Falta el nombre", "Escribe el nombre del nuevo nivel.");
                return;
            }
            if (!programas.arbol().insertar(padre.getText().trim(), h, lado.getValue())) {
                alerta(Alert.AlertType.ERROR, "No se pudo insertar",
                        "Verifica que el padre exista, que el lado " + lado.getValue()
                                + " esté libre (máximo 2 hijos) y que el nombre no se repita.");
                return;
            }
            resaltadoPrograma = h;
            hijo.clear();
            dibujarProgramas();
        });

        TextField nombre = new TextField();
        nombre.setPromptText("Nombre a buscar / eliminar");
        Button buscar = boton("Buscar", false);
        buscar.setOnAction(e -> {
            var n = programas.arbol().buscar(nombre.getText());
            if (n == null) {
                resaltadoPrograma = null;
                salidaProgramas.setText("Buscar \"" + nombre.getText().trim() + "\": no existe en el árbol.");
            } else {
                resaltadoPrograma = n.getNombre();
                salidaProgramas.setText("Buscar \"" + n.getNombre() + "\": encontrado ("
                        + (n.esHoja() ? "hoja" : "nodo interno") + ").");
            }
            dibujarProgramas();
        });
        Button eliminar = boton("Eliminar subárbol", false);
        eliminar.setOnAction(e -> {
            int quitados = programas.arbol().eliminar(nombre.getText());
            salidaProgramas.setText(quitados == 0
                    ? "Eliminar: no existe \"" + nombre.getText().trim() + "\"."
                    : "Eliminar \"" + nombre.getText().trim() + "\": se quitaron " + quitados + " nodo(s).");
            resaltadoPrograma = null;
            dibujarProgramas();
        });
        Button restablecer = boton("Restablecer", false);
        restablecer.setOnAction(e -> {
            programas.restablecer();
            resaltadoPrograma = null;
            dibujarProgramas();
        });

        HBox filaInsertar = new HBox(8, padre, hijo, lado, insertar);
        filaInsertar.setAlignment(Pos.CENTER_LEFT);
        HBox filaBuscar = new HBox(8, nombre, buscar, eliminar, restablecer);
        filaBuscar.setAlignment(Pos.CENTER_LEFT);

        salidaProgramas.getStyleClass().add("salida-recorrido");
        salidaProgramas.setMaxWidth(Double.MAX_VALUE);
        salidaProgramas.setText("Elige un recorrido para ver el orden de visita.");

        lienzoProgramas.setAlignment(Pos.CENTER_LEFT);
        dibujarProgramas();

        VBox panel = new VBox(12,
                cabecera("Programas y niveles", "Árbol binario · ArbolProgramas", datosProgramas),
                ayuda, desplazable(lienzoProgramas), recorridos, salidaProgramas,
                filaInsertar, filaBuscar);
        panel.getStyleClass().add("panel");
        return panel;
    }

    private void dibujarProgramas() {
        ArbolProgramas a = programas.arbol();
        lienzoProgramas.getChildren().setAll(
                DibujoArbol.crear(a.dibujar(), 132, 142, 74, resaltadoPrograma));
        datosProgramas.setText("nodos: " + a.tamanio() + " · altura: " + a.altura());
    }

    // ---- ABB de estudiantes ------------------------------------------------

    /**
     * Indice real de estudiantes (ABB ordenado por "apellido nombre id") que usa
     * la pestana Estudiantes: dibujo, altura y los tres recorridos.
     */
    private VBox seccionAbb() {
        ArbolBinarioBusqueda<Estudiante> abb = estudiantes.indicePorNombre();
        Label datos = new Label("nodos: " + abb.tamano() + " · altura: " + abb.altura());
        Label ayuda = new Label("Índice de la pestaña Estudiantes. Clave: apellido + nombre + id "
                + "(sin tildes). A la izquierda de cada nodo, claves menores; a la derecha, mayores. "
                + "El inorden sale ordenado alfabéticamente.");
        ayuda.getStyleClass().add("muted");
        ayuda.setWrapText(true);

        StackPane lienzo = new StackPane(DibujoArbol.crear(
                abb.dibujar(e -> e.getApellido()), 104, 114, 70, null));
        lienzo.setAlignment(Pos.CENTER_LEFT);

        Label salida = salida();
        Button pre = boton("Preorden", true);
        Button in = boton("Inorden", true);
        Button post = boton("Postorden", true);
        pre.setOnAction(e -> salida.setText("Preorden (raíz, izq, der):\n" + unir(etiquetas(abb.preorden()))));
        in.setOnAction(e -> salida.setText("Inorden (izq, raíz, der) = orden alfabético:\n"
                + unir(etiquetas(abb.enOrden()))));
        post.setOnAction(e -> salida.setText("Postorden (izq, der, raíz):\n" + unir(etiquetas(abb.postorden()))));

        VBox panel = new VBox(12,
                cabecera("Índice de estudiantes", "Árbol binario de búsqueda · ArbolBinarioBusqueda", datos),
                ayuda, desplazable(lienzo), new HBox(8, pre, in, post), salida);
        panel.getStyleClass().add("panel");
        return panel;
    }

    private static String[] etiquetas(Estudiante[] arr) {
        String[] r = new String[arr.length];
        for (int i = 0; i < arr.length; i++) {
            r[i] = arr[i].getApellido() + " " + arr[i].getNombre() + " (" + arr[i].getId() + ")";
        }
        return r;
    }

    // ---- Demo AVL ----------------------------------------------------------

    private VBox seccionAvlDemo() {
        Label ayuda = new Label("Escribe una secuencia de claves separadas por comas y pulsa Insertar o "
                + "Eliminar. Cada nodo muestra su factor de equilibrio FE = h(izq) − h(der); el registro "
                + "lista las rotaciones aplicadas para mantener |FE| ≤ 1.");
        ayuda.getStyleClass().add("muted");
        ayuda.setWrapText(true);

        TextField secuencia = new TextField("10,20,30,40,50");
        secuencia.setPrefWidth(260);
        Button insertar = boton("Insertar", true);
        Button eliminar = boton("Eliminar", false);
        Button buscar = boton("Buscar", false);
        Button limpiar = boton("Limpiar", false);
        insertar.setOnAction(e -> operarAvl(secuencia.getText(), true));
        eliminar.setOnAction(e -> operarAvl(secuencia.getText(), false));
        buscar.setOnAction(e -> buscarAvl(secuencia.getText()));
        limpiar.setOnAction(e -> {
            avlDemo.limpiar();
            avlDemo.limpiarLog();
            resaltadoAvl = null;
            salidaAvl.setText("Árbol vaciado.");
            dibujarAvl();
        });
        HBox filaOps = new HBox(8, secuencia, insertar, eliminar, buscar, limpiar);
        filaOps.setAlignment(Pos.CENTER_LEFT);

        // Secuencias de ejemplo para cada caso de rotacion.
        HBox ejemplos = new HBox(8, new Label("Ejemplos:"),
                ejemploAvl("Ascendente (RR)", "10,20,30,40,50", secuencia),
                ejemploAvl("Descendente (LL)", "50,40,30", secuencia),
                ejemploAvl("Caso LR", "30,10,20", secuencia),
                ejemploAvl("Caso RL", "10,30,20", secuencia));
        ejemplos.setAlignment(Pos.CENTER_LEFT);

        Button in = boton("Inorden", false);
        Button pre = boton("Preorden", false);
        Button post = boton("Postorden", false);
        in.setOnAction(e -> salidaAvl.setText("Inorden (ordenado):  " + unir(texto(avlDemo.inorden()))));
        pre.setOnAction(e -> salidaAvl.setText("Preorden:  " + unir(texto(avlDemo.preorden()))));
        post.setOnAction(e -> salidaAvl.setText("Postorden:  " + unir(texto(avlDemo.postorden()))));

        salidaAvl.getStyleClass().add("salida-recorrido");
        salidaAvl.setMaxWidth(Double.MAX_VALUE);
        salidaAvl.setText("Inserta una secuencia para empezar.");
        logAvl.getStyleClass().add("salida-recorrido");
        logAvl.setMaxWidth(Double.MAX_VALUE);
        Label tituloLog = new Label("Registro de rotaciones");
        tituloLog.getStyleClass().add("section-label");

        lienzoAvl.setAlignment(Pos.CENTER_LEFT);
        dibujarAvl();

        VBox panel = new VBox(12,
                cabecera("Demo AVL", "Árbol AVL · ArbolAVLSuscripciones", datosAvl),
                ayuda, filaOps, ejemplos, desplazable(lienzoAvl), new HBox(8, in, pre, post), salidaAvl,
                tituloLog, logAvl);
        panel.getStyleClass().add("panel");
        return panel;
    }

    private Button ejemploAvl(String texto, String valores, TextField destino) {
        Button b = TablaGrid.botonPill(texto, false);
        b.setOnAction(e -> {
            avlDemo.limpiar();
            avlDemo.limpiarLog();
            destino.setText(valores);
            operarAvl(valores, true);
        });
        return b;
    }

    /** Inserta o elimina, en orden, cada clave de la secuencia. */
    private void operarAvl(String texto, boolean insertar) {
        int[] claves = parsearClaves(texto);
        if (claves == null) {
            return;
        }
        int antes = avlDemo.logRotaciones().length;
        StringBuilder sb = new StringBuilder(insertar ? "Insertadas: " : "Eliminadas: ");
        for (int c : claves) {
            if (insertar) {
                avlDemo.insertar(c, null);
                sb.append(c).append(' ');
            } else if (avlDemo.eliminar(c)) {
                sb.append(c).append(' ');
            } else {
                sb.append("(").append(c).append(" no existe) ");
            }
        }
        int nuevas = avlDemo.logRotaciones().length - antes;
        sb.append("· rotaciones aplicadas: ").append(nuevas);
        salidaAvl.setText(sb.toString());
        resaltadoAvl = null;
        dibujarAvl();
    }

    private void buscarAvl(String texto) {
        int[] claves = parsearClaves(texto);
        if (claves == null || claves.length == 0) {
            return;
        }
        int c = claves[0];
        if (avlDemo.contiene(c)) {
            resaltadoAvl = String.valueOf(c);
            salidaAvl.setText("Buscar " + c + ": encontrado (FE = " + avlDemo.factorEquilibrio(c) + ").");
        } else {
            resaltadoAvl = null;
            salidaAvl.setText("Buscar " + c + ": no existe en el árbol.");
        }
        dibujarAvl();
    }

    /** Convierte "10, 20,30" en {10, 20, 30}; muestra un error y devuelve null si no es valido. */
    private int[] parsearClaves(String texto) {
        String[] partes = texto.split(",");
        int validas = 0;
        int[] tmp = new int[partes.length];
        try {
            for (String p : partes) {
                if (!p.isBlank()) {
                    tmp[validas++] = Integer.parseInt(p.trim());
                }
            }
        } catch (NumberFormatException ex) {
            alerta(Alert.AlertType.ERROR, "Secuencia inválida",
                    "Escribe números enteros separados por comas, por ejemplo 10,20,30.");
            return null;
        }
        int[] claves = new int[validas];
        for (int i = 0; i < validas; i++) {
            claves[i] = tmp[i];
        }
        return claves;
    }

    private void dibujarAvl() {
        lienzoAvl.getChildren().setAll(DibujoArbol.crear(avlDemo.dibujar(), 46, 92, 64, resaltadoAvl));
        datosAvl.setText("nodos: " + avlDemo.tamanio() + " · altura: " + avlDemo.altura()
                + (avlDemo.estaBalanceado() ? " · balanceado ✔" : " · ¡desbalanceado!"));
        String[] log = avlDemo.logRotaciones();
        if (log.length == 0) {
            logAvl.setText("(sin rotaciones)");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < log.length; i++) {
                sb.append(i == 0 ? "" : "\n").append(i + 1).append(". ").append(log[i]);
            }
            logAvl.setText(sb.toString());
        }
    }

    private static String[] texto(int[] claves) {
        String[] r = new String[claves.length];
        for (int i = 0; i < claves.length; i++) {
            r[i] = String.valueOf(claves[i]);
        }
        return r;
    }

    // ---- Indice AVL real de suscripciones ----------------------------------

    private VBox seccionAvlReal() {
        ArbolAVLSuscripciones real = suscripciones.indicePorId();
        Label datos = new Label("nodos: " + real.tamanio() + " · altura: " + real.altura());
        Label ayuda = new Label("Índice que usa SuscripcionService: clave = N.º de suscripción. Se carga "
                + "desde la base de datos al iniciar y se sincroniza al abonar, consumir o cancelar; la "
                + "búsqueda por N.º de la pestaña Suscripciones lo recorre en O(log n).");
        ayuda.getStyleClass().add("muted");
        ayuda.setWrapText(true);
        StackPane lienzo = new StackPane(DibujoArbol.crear(real.dibujar(), 46, 92, 64, null));
        lienzo.setAlignment(Pos.CENTER_LEFT);
        Label inorden = new Label("Inorden:  " + unir(texto(real.inorden())));
        inorden.getStyleClass().add("salida-recorrido");
        inorden.setMaxWidth(Double.MAX_VALUE);
        VBox panel = new VBox(12,
                cabecera("Índice de suscripciones", "Árbol AVL · datos reales", datos),
                ayuda, desplazable(lienzo), inorden);
        panel.getStyleClass().add("panel");
        return panel;
    }

    // ---- Grafo de estados --------------------------------------------------

    private VBox seccionGrafo() {
        MaquinaEstadosSuscripcion m = suscripciones.maquinaEstados();
        VBox filas = new VBox(6);
        for (EstadoSuscripcion e : m.estados()) {
            Label l = new Label(String.format("%-10s →  %-22s   BFS alcanzables: %s",
                    e, nombres(m.siguientes(e)), nombres(m.alcanzablesDesde(e))));
            l.getStyleClass().add("salida-recorrido");
            l.setMaxWidth(Double.MAX_VALUE);
            filas.getChildren().add(l);
        }
        Label ayuda = new Label("Transiciones permitidas entre estados de una suscripción "
                + "(listas de adyacencia) y estados alcanzables con un recorrido en anchura.");
        ayuda.getStyleClass().add("muted");
        VBox panel = new VBox(12,
                cabecera("Estados de suscripción", "Grafo dirigido · GrafoDirigido", null),
                ayuda, filas);
        panel.getStyleClass().add("panel");
        return panel;
    }

    private static String nombres(EstadoSuscripcion[] estados) {
        if (estados.length == 0) {
            return "(ninguno)";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < estados.length; i++) {
            sb.append(i == 0 ? "" : ", ").append(estados[i]);
        }
        return sb.toString();
    }
}
