package com.yaku.ui;

import com.yaku.model.Estudiante;
import com.yaku.model.Suscripcion;
import com.yaku.service.AsistenciaService;
import com.yaku.service.EstudianteService;
import com.yaku.service.SuscripcionService;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;

/**
 * Panel "Recepcion": fila de espera FIFO ({@code ColaRecepcion}).
 * <ul>
 *   <li>"Llega alumno" → {@code enqueue} del alumno elegido.</li>
 *   <li>"Atender siguiente" → {@code dequeue} del frente y registro de su
 *       asistencia (valida la suscripcion y descuenta una clase).</li>
 * </ul>
 * La tabla muestra la cola del frente (1.º) al final.
 */
public class RecepcionPanel extends VBox {

    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final EstudianteService estudiantes;
    private final SuscripcionService suscripciones;
    private final AsistenciaService asistencias;
    private final Runnable alRegistrar;

    private final ComboBox<Estudiante> comboAlumno = new ComboBox<>();
    private final Button atender = new Button("Atender siguiente ▶");
    private final TablaGrid tabla = new TablaGrid(new TablaGrid.Columna[]{
            new TablaGrid.Columna("TURNO", 80, false),
            new TablaGrid.Columna("ALUMNO", 0, false),
            new TablaGrid.Columna("ID", 120, false),
            new TablaGrid.Columna("LLEGÓ", 110, false),
            new TablaGrid.Columna("SALDO", 110, true)},
            "Nadie en espera. Usa \"Llega alumno\" para encolar.")
            .conCabecera("Fila de espera (frente → final)");

    /**
     * @param alRegistrar accion a ejecutar tras atender (refresca las demas
     *                    secciones de la pantalla).
     */
    public RecepcionPanel(EstudianteService estudiantes, SuscripcionService suscripciones,
                          AsistenciaService asistencias, Runnable alRegistrar) {
        this.estudiantes = estudiantes;
        this.suscripciones = suscripciones;
        this.asistencias = asistencias;
        this.alRegistrar = alRegistrar;

        Label titulo = new Label("Recepción");
        titulo.getStyleClass().add("card-title");
        Label tag = new Label("Cola FIFO · enqueue / dequeue");
        tag.getStyleClass().add("estructura-tag");
        HBox cabecera = new HBox(10, titulo, tag);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        comboAlumno.setPromptText("Alumno que llega a la piscina...");
        comboAlumno.setConverter(new StringConverter<>() {
            @Override public String toString(Estudiante e) {
                return e == null ? "" : e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")";
            }
            @Override public Estudiante fromString(String s) { return null; }
        });
        comboAlumno.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(comboAlumno, Priority.ALWAYS);

        Button llega = new Button("Llega alumno");
        llega.getStyleClass().add("btn-secondary");
        llega.setOnAction(e -> llegaAlumno());
        atender.getStyleClass().add("btn-accent");
        atender.setOnAction(e -> atenderSiguiente());

        HBox fila = new HBox(12, comboAlumno, llega, atender);
        fila.setAlignment(Pos.CENTER_LEFT);

        tabla.setMinHeight(170);
        getChildren().addAll(cabecera, fila, tabla);
        setSpacing(12);
        getStyleClass().add("panel");
        refrescar();
    }

    /** Recarga el combo de alumnos y la tabla de la cola. */
    public final void refrescar() {
        comboAlumno.setItems(FXCollections.observableArrayList(estudiantes.listarTodos()));
        AsistenciaService.Llegada[] espera = asistencias.filaDeEspera();
        Node[][] filas = new Node[espera.length][];
        for (int i = 0; i < espera.length; i++) {
            filas[i] = construirFila(i + 1, espera[i]);
        }
        tabla.mostrar(filas);
        tabla.setContador(espera.length + " en espera");
        atender.setDisable(espera.length == 0);
    }

    private Node[] construirFila(int turno, AsistenciaService.Llegada l) {
        Estudiante e = estudiantes.buscarPorId(l.estudianteId());
        Label num = TablaGrid.celda(turno + "º", "cell-mono");
        if (turno == 1) {
            num.setStyle("-fx-text-fill:#2a9d8f; -fx-font-weight:700;");
        }
        Label nombre = TablaGrid.celda(e == null ? l.estudianteId() : e.getNombre() + " " + e.getApellido(), null);
        nombre.setStyle("-fx-font-weight:500;");
        Label id = TablaGrid.celda(l.estudianteId(), "cell-id");
        Label hora = TablaGrid.celda(l.hora().format(FMT_HORA), "cell-mono");
        Suscripcion s = suscripciones.obtenerActiva(l.estudianteId());
        Label saldo = TablaGrid.celda(s == null ? "sin saldo" : s.getClasesRestantes() + " clases", null);
        if (s == null) {
            saldo.setStyle("-fx-text-fill:#c0634f;");
        }
        return new Node[]{num, nombre, id, hora, saldo};
    }

    private void llegaAlumno() {
        Estudiante e = comboAlumno.getValue();
        if (e == null) {
            alerta(Alert.AlertType.WARNING, "Falta el alumno", "Selecciona el alumno que llegó.");
            return;
        }
        if (asistencias.llegaAlumno(e.getId()) == AsistenciaService.ResultadoLlegada.YA_EN_COLA) {
            alerta(Alert.AlertType.INFORMATION, "Ya está en la fila",
                    e.getNombre() + " ya se encuentra esperando en la recepción.");
        }
        comboAlumno.setValue(null);
        refrescar();
    }

    private void atenderSiguiente() {
        AsistenciaService.Atencion at = asistencias.atenderSiguiente();
        if (at == null) {
            return;
        }
        Estudiante e = estudiantes.buscarPorId(at.llegada().estudianteId());
        String quien = e == null ? at.llegada().estudianteId() : e.getNombre() + " " + e.getApellido();
        AsistenciaService.Registro r = at.registro();
        switch (r.resultado()) {
            case REGISTRADA -> alerta(Alert.AlertType.INFORMATION, "Asistencia registrada",
                    quien + " fue atendido. Le quedan " + r.clasesRestantes() + " clases"
                            + (r.agotada() ? " (suscripción AGOTADA)." : "."));
            case SIN_SUSCRIPCION_ACTIVA -> alerta(Alert.AlertType.ERROR, "No se registró la asistencia",
                    quien + " salió de la fila, pero no tiene una suscripción activa con clases.");
            case SIN_CLASES -> alerta(Alert.AlertType.ERROR, "No se registró la asistencia",
                    quien + " salió de la fila, pero no tiene clases disponibles.");
        }
        refrescar();
        alRegistrar.run();
    }

    private void alerta(Alert.AlertType tipo, String encabezado, String detalle) {
        Alert a = new Alert(tipo, detalle, ButtonType.OK);
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
