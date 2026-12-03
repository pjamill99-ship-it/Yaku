package com.yaku.ui;

import com.yaku.estructuras.CatalogoPaquetes;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Estudiante;
import com.yaku.model.Paquete;
import com.yaku.model.Suscripcion;
import com.yaku.repository.RepositorioException;
import com.yaku.service.CatalogoService;
import com.yaku.service.Comando;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.SuscripcionService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * Modulo de suscripciones.
 *
 * <ul>
 *   <li><b>Catalogo de paquetes</b> (arreglo {@link CatalogoPaquetes}): tabla
 *       con Agregar, Editar y Eliminar (insertar, actualizar y eliminar con
 *       desplazamiento), busqueda secuencial por cantidad de clases, orden por
 *       precio por clase e "Importar paquetes promocionales" (fusion). Antes
 *       de cada cambio se copia el arreglo y la copia se apila en el deshacer.</li>
 *   <li><b>Suscripciones</b>: tabla ordenada por apellido (inorden del ABB de
 *       estudiantes) con Abonar y Cancelar; Cancelar se habilita segun el
 *       grafo de estados.</li>
 *   <li><b>Indice de saldos (AVL)</b>: seccion plegable {@link IndiceSaldosPanel}.</li>
 * </ul>
 */
public class SuscripcionesVista extends VBox {

    private static final Locale ES_PE = new Locale("es", "PE");
    private static final DateTimeFormatter FMT_FECHA =
            DateTimeFormatter.ofPattern("d MMM yyyy", ES_PE);

    private final EstudianteService estudiantes;
    private final SuscripcionService suscripciones;
    private final CatalogoService catalogos;
    private final GestorDeshacer gestor;

    /** Seccion plegable con el indice AVL de saldos. */
    private final IndiceSaldosPanel panelIndice;

    private final Label ocupacionCatalogo = new Label();
    private final Label estadoCatalogo = new Label();
    private final TextField campoBuscarClases = new TextField();
    private int resaltadoCatalogo = -1;

    private final TablaGrid tablaCatalogo = new TablaGrid(new TablaGrid.Columna[]{
            new TablaGrid.Columna("POS.", 60, false),
            new TablaGrid.Columna("PAQUETE", 0, false),
            new TablaGrid.Columna("CLASES", 90, true),
            new TablaGrid.Columna("PRECIO", 110, true),
            new TablaGrid.Columna("S/ POR CLASE", 130, true),
            new TablaGrid.Columna("", 90, true)},
            "El catálogo está vacío. Usa \"Agregar\" para crear un paquete.")
            .conCabecera("Catálogo de paquetes");

    private final TablaGrid tabla = new TablaGrid(new TablaGrid.Columna[]{
            new TablaGrid.Columna("ALUMNO", 0, false),
            new TablaGrid.Columna("ESTADO", 140, false),
            new TablaGrid.Columna("CLASES", 120, true),
            new TablaGrid.Columna("INICIO", 130, false),
            new TablaGrid.Columna("ACCIONES", 210, true)},
            "Aún no hay suscripciones. Usa \"Abonar clases\" para crear una.")
            .conCabecera("Suscripciones");

    public SuscripcionesVista(EstudianteService estudiantes, SuscripcionService suscripciones,
                              CatalogoService catalogos, GestorDeshacer gestor) {
        this.estudiantes = estudiantes;
        this.suscripciones = suscripciones;
        this.catalogos = catalogos;
        this.gestor = gestor;
        this.panelIndice = new IndiceSaldosPanel(suscripciones, estudiantes);

        setSpacing(0);
        HBox encabezado = construirEncabezado();
        VBox catalogo = construirSeccionCatalogo();
        getChildren().addAll(encabezado, catalogo, tabla, panelIndice);
        VBox.setMargin(encabezado, new Insets(0, 0, 20, 0));
        VBox.setMargin(catalogo, new Insets(0, 0, 18, 0));
        VBox.setMargin(panelIndice, new Insets(18, 0, 0, 0));
        tabla.setMinHeight(320);

        refrescarCatalogo();
        refrescar();
    }

    // ---- Encabezado --------------------------------------------------------

    private HBox construirEncabezado() {
        Label titulo = new Label("Suscripciones");
        titulo.getStyleClass().add("h1");
        Label sub = new Label("Catálogo de paquetes, saldos de clases prepagadas y estados");
        sub.getStyleClass().add("subtitle");
        VBox textos = new VBox(5, titulo, sub);

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);

        Button abonar = new Button("Abonar clases");
        abonar.getStyleClass().add("btn-primary");
        abonar.setOnAction(e -> abonarClases(null));

        HBox fila = new HBox(10, textos, esp, abonar);
        fila.setAlignment(Pos.BOTTOM_LEFT);
        return fila;
    }

    // ---- Catalogo de paquetes (arreglo) -------------------------------------

    private VBox construirSeccionCatalogo() {
        Label tag = new Label("Arreglo Paquete[" + CatalogoService.CAPACIDAD + "] + contador");
        tag.getStyleClass().add("estructura-tag");
        ocupacionCatalogo.getStyleClass().add("muted");

        Button agregar = new Button("+ Agregar paquete");
        agregar.getStyleClass().add("btn-secondary");
        agregar.setOnAction(e -> agregarPaquete());
        Button ordenar = new Button("Ordenar por S/ por clase");
        ordenar.getStyleClass().add("btn-secondary");
        ordenar.setOnAction(e -> aplicar(catalogos.ordenarPorPrecioPorClase(), "Catálogo: ordenar por precio por clase"));
        Button importar = new Button("Importar paquetes promocionales");
        importar.getStyleClass().add("btn-secondary");
        importar.setOnAction(e -> importarPromociones());

        campoBuscarClases.setPromptText("N.º de clases");
        campoBuscarClases.setPrefWidth(110);
        campoBuscarClases.setOnAction(e -> buscarPorClases());
        Button buscar = new Button("Buscar");
        buscar.getStyleClass().add("btn-secondary");
        buscar.setOnAction(e -> buscarPorClases());

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox barra = new HBox(10, tag, ocupacionCatalogo, esp, campoBuscarClases, buscar, agregar, ordenar, importar);
        barra.setAlignment(Pos.CENTER_LEFT);

        estadoCatalogo.getStyleClass().add("muted");
        tablaCatalogo.setMinHeight(150);
        return new VBox(10, barra, tablaCatalogo, estadoCatalogo);
    }

    /** Recorre el arreglo y pinta una fila por posicion ocupada; ★ en el mejor precio por clase. */
    private void refrescarCatalogo() {
        CatalogoPaquetes catalogo = catalogos.catalogo();
        Paquete[] paquetes = catalogo.recorrer();
        int mejor = catalogo.indiceMejorPrecio();
        Node[][] filas = new Node[paquetes.length][];
        for (int i = 0; i < paquetes.length; i++) {
            filas[i] = filaPaquete(i, paquetes[i], i == mejor);
        }
        tablaCatalogo.mostrar(filas);
        ocupacionCatalogo.setText("ocupación " + catalogo.tamanio() + " / " + catalogo.capacidad());
        tablaCatalogo.setContador(catalogo.estaLleno() ? "capacidad alcanzada" : (catalogo.capacidad()
                - catalogo.tamanio()) + " posiciones libres");
    }

    private Node[] filaPaquete(int i, Paquete p, boolean mejor) {
        Label pos = TablaGrid.celda(String.valueOf(i), "cell-mono");
        Label nombre = TablaGrid.celda(p.nombre(), null);
        nombre.setStyle("-fx-font-weight:600;");
        HBox celdaNombre = new HBox(8, nombre);
        celdaNombre.setAlignment(Pos.CENTER_LEFT);
        if (mejor) {
            Label badge = new Label("★ mejor precio por clase");
            badge.getStyleClass().addAll("badge", "badge-activa");
            celdaNombre.getChildren().add(badge);
        }
        if (i == resaltadoCatalogo) {
            Label hallado = new Label("encontrado");
            hallado.getStyleClass().addAll("badge", "badge-agotada");
            celdaNombre.getChildren().add(hallado);
        }
        Label clases = TablaGrid.celda(String.valueOf(p.clases()), "cell-mono");
        Label precio = TablaGrid.celda(String.format(ES_PE, "S/ %.2f", p.precio()), "cell-mono");
        Label porClase = TablaGrid.celda(String.format(ES_PE, "S/ %.2f", CatalogoPaquetes.precioPorClase(p)), "cell-mono");

        Button editar = TablaGrid.botonIcono(TablaGrid.ICONO_EDITAR, false);
        editar.setOnAction(e -> editarPaquete(i));
        Button eliminar = TablaGrid.botonIcono(TablaGrid.ICONO_ELIMINAR, true);
        eliminar.setOnAction(e -> eliminarPaquete(i, p));
        HBox acciones = new HBox(6, editar, eliminar);
        acciones.setAlignment(Pos.CENTER_RIGHT);
        return new Node[]{pos, celdaNombre, clases, precio, porClase, acciones};
    }

    private void agregarPaquete() {
        if (catalogos.catalogo().estaLleno()) {
            error("Catálogo lleno", "Se alcanzó la capacidad del arreglo (" + CatalogoService.CAPACIDAD
                    + " paquetes). Elimina uno antes de agregar otro.");
            return;
        }
        dialogoPaquete("Agregar paquete", null).ifPresent(p ->
                aplicar(catalogos.agregar(p), "Catálogo: agregar «" + p.nombre() + "»"));
    }

    private void editarPaquete(int i) {
        Paquete actual = catalogos.catalogo().obtener(i);
        dialogoPaquete("Editar paquete", actual).ifPresent(p ->
                aplicar(catalogos.editar(i, p), "Catálogo: editar «" + actual.nombre() + "»"));
    }

    private void eliminarPaquete(int i, Paquete p) {
        Alert c = new Alert(Alert.AlertType.CONFIRMATION, "¿Eliminar el paquete «" + p.nombre()
                + "»? Los paquetes siguientes se desplazan una posición.", ButtonType.YES, ButtonType.NO);
        c.setHeaderText(null);
        if (c.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            aplicar(catalogos.eliminar(i), "Catálogo: eliminar «" + p.nombre() + "»");
        }
    }

    private void importarPromociones() {
        CatalogoService.Cambio cambio = catalogos.importarPromociones();
        switch (cambio.resultado()) {
            case SIN_CAMBIOS -> info("Catálogo al día", "Las promociones de temporada ya estaban en el catálogo.");
            case CATALOGO_LLENO -> error("Catálogo lleno", "Las promociones no caben en el arreglo de "
                    + CatalogoService.CAPACIDAD + " posiciones.");
            default -> {
                aplicar(cambio, "Catálogo: importar " + cambio.agregados() + " promoción(es)");
                estadoCatalogo.setText("Se fusionaron " + cambio.agregados()
                        + " paquete(s) de temporada sin duplicar nombres.");
            }
        }
    }

    /**
     * Aplica el resultado de un cambio del catalogo: si se hizo, apila en el
     * deshacer la restauracion de la copia anterior del arreglo.
     */
    private void aplicar(CatalogoService.Cambio cambio, String descripcion) {
        switch (cambio.resultado()) {
            case NOMBRE_REPETIDO -> error("Nombre repetido", "Ya existe otro paquete con ese nombre.");
            case CATALOGO_LLENO -> error("Catálogo lleno", "Se alcanzó la capacidad del arreglo ("
                    + CatalogoService.CAPACIDAD + " paquetes).");
            case SIN_CAMBIOS -> { }
            case HECHO -> {
                gestor.registrar(new Comando(descripcion, () -> catalogos.restaurar(cambio.anterior())));
                estadoCatalogo.setText(descripcion + " · se guardó una copia del arreglo para poder deshacer.");
            }
        }
        resaltadoCatalogo = -1;
        refrescarCatalogo();
    }

    /** Busqueda secuencial en el arreglo por cantidad de clases. */
    private void buscarPorClases() {
        try {
            int clases = Integer.parseInt(campoBuscarClases.getText().trim());
            resaltadoCatalogo = catalogos.catalogo().buscarPorClases(clases);
            estadoCatalogo.setText(resaltadoCatalogo == -1
                    ? "Búsqueda secuencial: no hay un paquete de " + clases + " clases."
                    : "Búsqueda secuencial: paquete de " + clases + " clases en la posición " + resaltadoCatalogo + ".");
        } catch (NumberFormatException ex) {
            resaltadoCatalogo = -1;
            estadoCatalogo.setText("Ingresa un número de clases para buscar.");
        }
        refrescarCatalogo();
    }

    // ---- Tabla de suscripciones --------------------------------------------

    /**
     * Las filas salen ya ordenadas por apellido y nombre porque se recorre el
     * ABB de estudiantes en inorden (no se ordena con Comparator); el saldo de
     * cada alumno se consulta en el AVL. Se hacen dos pasadas: una cuenta los
     * alumnos con suscripcion y la otra arma las filas.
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
        tabla.setContador(conSuscripcion + " suscripciones");
        panelIndice.refrescar();
    }

    private Node[] construirFila(Estudiante e, Suscripcion s) {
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

    private void abonarClases(Estudiante fijo) {
        try {
            if (DialogoAbono.mostrar(fijo, estudiantes, suscripciones, catalogos, gestor)) {
                refrescar();
            }
        } catch (RepositorioException ex) {
            error("No se pudo abonar", ex.getMessage());
        }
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

    // ---- Auxiliares --------------------------------------------------------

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
            if (n.isEmpty() || n.length() > 40 || c <= 0 || p < 0) {
                throw new NumberFormatException();
            }
            return Optional.of(new Paquete(n, c, p));
        } catch (NumberFormatException ex) {
            error("Datos inválidos", "Ingresa un nombre (máx. 40 caracteres), clases > 0 y un precio válido.");
            return Optional.empty();
        }
    }

    private void info(String encabezado, String detalle) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, detalle, ButtonType.OK);
        a.setTitle("Información");
        a.setHeaderText(encabezado);
        a.showAndWait();
    }

    private void error(String encabezado, String detalle) {
        Alert a = new Alert(Alert.AlertType.ERROR, detalle, ButtonType.OK);
        a.setTitle("Error");
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
