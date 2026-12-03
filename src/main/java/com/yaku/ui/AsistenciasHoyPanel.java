package com.yaku.ui;

import com.yaku.estructuras.ListaEnlazadaAsistencias;
import com.yaku.model.Estudiante;
import com.yaku.model.RegistroAsistencia;
import com.yaku.model.Suscripcion;
import com.yaku.repository.RepositorioException;
import com.yaku.service.AsistenciaService;
import com.yaku.service.Comando;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.SuscripcionService;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

/**
 * Seccion "Registradas hoy" de la pantalla Asistencias, alimentada por la
 * {@link ListaEnlazadaAsistencias} que mantiene {@link AsistenciaService}.
 *
 * <ul>
 *   <li>"Ordenar por" hora / alumno / id llama al ordenamiento por insercion
 *       de la lista (reenlaza nodos; sin Comparator).</li>
 *   <li>"Buscar" filtra por codigo de alumno con la busqueda secuencial de la
 *       lista.</li>
 *   <li>"Anular" elimina la asistencia por id (BD y lista), devuelve la clase y
 *       apila la accion inversa en el deshacer.</li>
 * </ul>
 */
public class AsistenciasHoyPanel extends VBox {

    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] ORDENES = {"Hora", "Alumno", "N.º de registro (id)"};

    private final EstudianteService estudiantes;
    private final SuscripcionService suscripciones;
    private final AsistenciaService asistencias;
    private final GestorDeshacer gestor;
    private final Runnable alCambiar;

    private final ComboBox<String> comboOrden = new ComboBox<>();
    private final TextField campoCodigo = new TextField();
    private final Label estado = new Label();
    private String filtroCodigo;

    private final TablaGrid tabla = new TablaGrid(new TablaGrid.Columna[]{
            new TablaGrid.Columna("HORA", 80, false),
            new TablaGrid.Columna("ALUMNO", 0, false),
            new TablaGrid.Columna("CÓDIGO", 110, false),
            new TablaGrid.Columna("N.º REGISTRO", 120, true),
            new TablaGrid.Columna("SALDO ACTUAL", 130, true),
            new TablaGrid.Columna("", 100, true)},
            "Aún no hay asistencias registradas hoy.")
            .conCabecera("Registradas hoy");

    /**
     * @param alCambiar se ejecuta tras anular (refresca otras secciones).
     */
    public AsistenciasHoyPanel(EstudianteService estudiantes, SuscripcionService suscripciones,
                               AsistenciaService asistencias, GestorDeshacer gestor, Runnable alCambiar) {
        this.estudiantes = estudiantes;
        this.suscripciones = suscripciones;
        this.asistencias = asistencias;
        this.gestor = gestor;
        this.alCambiar = alCambiar;

        Label tag = new Label("Lista enlazada simple · TAD_GestionAsistencia");
        tag.getStyleClass().add("estructura-tag");

        comboOrden.getItems().addAll(ORDENES);
        comboOrden.getSelectionModel().select(asistencias.ordenDelDia().ordinal());
        comboOrden.valueProperty().addListener((o, ov, nv) -> ordenar());

        campoCodigo.setPromptText("Código de alumno (EST001)");
        campoCodigo.setPrefWidth(190);
        campoCodigo.setOnAction(e -> buscar());
        Button buscar = new Button("Buscar");
        buscar.getStyleClass().add("btn-secondary");
        buscar.setOnAction(e -> buscar());
        Button limpiar = new Button("Ver todas");
        limpiar.getStyleClass().add("btn-secondary");
        limpiar.setOnAction(e -> {
            filtroCodigo = null;
            campoCodigo.clear();
            refrescar();
        });

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox barra = new HBox(10, tag, esp, new Label("Ordenar por:"), comboOrden, campoCodigo, buscar, limpiar);
        barra.setAlignment(Pos.CENTER_LEFT);

        estado.getStyleClass().add("muted");
        tabla.setMinHeight(240);
        getChildren().addAll(barra, tabla, estado);
        setSpacing(10);
        refrescar();
    }

    /** Recorre la lista del dia (o el resultado de la busqueda) y pinta la tabla. */
    public final void refrescar() {
        ListaEnlazadaAsistencias delDia = asistencias.asistenciasDeHoy();
        RegistroAsistencia[] registros = filtroCodigo == null
                ? delDia.recorrer()
                : asistencias.buscarHoyPorAlumno(filtroCodigo);
        Node[][] filas = new Node[registros.length][];
        for (int i = 0; i < registros.length; i++) {
            filas[i] = construirFila(registros[i]);
        }
        tabla.mostrar(filas);
        tabla.setContador(filtroCodigo == null
                ? delDia.obtenerTamanio() + " en total"
                : registros.length + " de " + delDia.obtenerTamanio() + " · " + filtroCodigo);
    }

    private void ordenar() {
        AsistenciaService.Orden orden = AsistenciaService.Orden.values()[comboOrden.getSelectionModel().getSelectedIndex()];
        asistencias.ordenarDelDia(orden, estudiantes::claveOrdenAlumno);
        estado.setText("Lista reordenada por " + comboOrden.getValue().toLowerCase()
                + " (ordenamiento por inserción sobre los nodos).");
        refrescar();
    }

    private void buscar() {
        String codigo = campoCodigo.getText().trim().toUpperCase();
        filtroCodigo = codigo.isEmpty() ? null : codigo;
        if (filtroCodigo != null) {
            int n = asistencias.buscarHoyPorAlumno(filtroCodigo).length;
            estado.setText("Búsqueda secuencial en la lista: " + n + " asistencia(s) de " + filtroCodigo + " hoy.");
        }
        refrescar();
    }

    private Node[] construirFila(RegistroAsistencia a) {
        Estudiante e = estudiantes.buscarPorId(a.getEstudianteId());
        Label hora = TablaGrid.celda(a.getHora().format(FMT_HORA), "cell-mono");
        Label nombre = TablaGrid.celda(e != null ? e.getNombre() + " " + e.getApellido() : a.getEstudianteId(), null);
        nombre.setStyle("-fx-font-weight:500;");
        Label id = TablaGrid.celda(a.getEstudianteId(), "cell-id");
        Label registro = TablaGrid.celda("#" + a.getId(), "cell-mono");
        Suscripcion s = suscripciones.obtenerSuscripcion(a.getEstudianteId());
        Label saldo = TablaGrid.celda(s == null ? "—" : s.getClasesRestantes() + " clases", null);
        saldo.setStyle("-fx-font-size:13px; -fx-text-fill:#5a6b70;");
        Button anular = TablaGrid.botonPill("Anular", false);
        anular.setOnAction(ev -> anular(a, e));
        return new Node[]{hora, nombre, id, registro, saldo, anular};
    }

    private void anular(RegistroAsistencia a, Estudiante e) {
        String quien = e != null ? e.getNombre() + " " + e.getApellido() : a.getEstudianteId();
        Alert c = new Alert(Alert.AlertType.CONFIRMATION, "¿Anular la asistencia #" + a.getId() + " de " + quien
                + " (" + a.getHora().format(FMT_HORA) + ")? Se le devolverá la clase.", ButtonType.YES, ButtonType.NO);
        c.setHeaderText(null);
        c.setTitle("Anular asistencia");
        if (c.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            AsistenciaService.Anulacion anulacion = asistencias.anular(a.getId());
            if (anulacion.registro() == null) {
                estado.setText("La asistencia #" + a.getId() + " ya no existe.");
            } else {
                gestor.registrar(new Comando("Anulación de asistencia #" + a.getId() + " (" + a.getEstudianteId() + ")",
                        () -> asistencias.deshacerAnulacion(anulacion)));
                estado.setText("Asistencia #" + a.getId() + " anulada"
                        + (anulacion.claseDevuelta() ? " y clase devuelta a " + a.getEstudianteId() + "." : ".")
                        + " Puedes deshacerlo desde Historial.");
            }
        } catch (RepositorioException ex) {
            Alert err = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
            err.setHeaderText("No se pudo anular la asistencia");
            err.showAndWait();
        }
        refrescar();
        alCambiar.run();
    }
}
