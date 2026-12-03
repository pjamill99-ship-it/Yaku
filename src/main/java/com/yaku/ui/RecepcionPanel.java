package com.yaku.ui;

import com.yaku.estructuras.MatrizHorarios;
import com.yaku.model.Estudiante;
import com.yaku.model.Suscripcion;
import com.yaku.repository.RepositorioException;
import com.yaku.service.AsistenciaService;
import com.yaku.service.CatalogoService;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.RecepcionService;
import com.yaku.service.SuscripcionService;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;

/**
 * Panel "Fila de recepcion" de la pantalla Asistencias (cola FIFO de
 * {@link RecepcionService}).
 *
 * <ul>
 *   <li>Buscador de alumno: busqueda por prefijo en vivo en el ABB de
 *       estudiantes (o por codigo exacto) que llena el combo.</li>
 *   <li>"Llegó" → enqueue; se rechaza si el alumno ya esta en la fila.</li>
 *   <li>Tabla de la fila en orden de llegada (recorrido de la cola) con
 *       posicion, alumno, hora de llegada, saldo actual (consulta al AVL) y si
 *       le corresponde turno hoy (matriz de horarios, informativo).</li>
 *   <li>"Siguiente en fila: X" (frente) y "Atender siguiente" (dequeue +
 *       registro de asistencia); deshabilitado con la fila vacia. Si el alumno
 *       no tiene saldo se muestra el motivo, sale de la fila igual y se ofrece
 *       abonar.</li>
 * </ul>
 */
public class RecepcionPanel extends VBox {

    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final EstudianteService estudiantes;
    private final SuscripcionService suscripciones;
    private final RecepcionService recepcion;
    private final CatalogoService catalogos;
    private final GestorDeshacer gestor;
    private final Runnable alAtender;

    private final TextField buscador = new TextField();
    private final ComboBox<Estudiante> comboAlumno = new ComboBox<>();
    private final Label indicadorTurno = new Label();
    private final Label siguiente = new Label();
    private final Button atender = new Button("Atender siguiente ▶");
    private final TablaGrid tabla = new TablaGrid(new TablaGrid.Columna[]{
            new TablaGrid.Columna("POS.", 60, false),
            new TablaGrid.Columna("ALUMNO", 0, false),
            new TablaGrid.Columna("CÓDIGO", 100, false),
            new TablaGrid.Columna("LLEGÓ", 100, false),
            new TablaGrid.Columna("SALDO", 110, true),
            new TablaGrid.Columna("TURNO HOY", 190, true)},
            "La fila está vacía. Cuando llegue un alumno, búscalo y pulsa \"Llegó\".")
            .conCabecera("Fila de recepción (orden de llegada)");

    /**
     * @param alAtender se ejecuta tras atender (refresca "Registradas hoy").
     */
    public RecepcionPanel(EstudianteService estudiantes, SuscripcionService suscripciones,
                          RecepcionService recepcion, CatalogoService catalogos,
                          GestorDeshacer gestor, Runnable alAtender) {
        this.estudiantes = estudiantes;
        this.suscripciones = suscripciones;
        this.recepcion = recepcion;
        this.catalogos = catalogos;
        this.gestor = gestor;
        this.alAtender = alAtender;

        Label tag = new Label("Cola FIFO · enqueue / dequeue / frente");
        tag.getStyleClass().add("estructura-tag");

        buscador.setPromptText("Buscar alumno por apellido o código…");
        buscador.setPrefWidth(260);
        buscador.textProperty().addListener((o, ov, nv) -> filtrarAlumnos(nv));
        buscador.setOnAction(e -> llego());

        comboAlumno.setPromptText("Alumno que llegó");
        comboAlumno.setConverter(new StringConverter<>() {
            @Override public String toString(Estudiante e) {
                return e == null ? "" : e.getApellido() + ", " + e.getNombre() + " (" + e.getId() + ")";
            }
            @Override public Estudiante fromString(String s) { return null; }
        });
        comboAlumno.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(comboAlumno, Priority.ALWAYS);
        comboAlumno.valueProperty().addListener((o, ov, nv) -> mostrarTurno(nv));

        Button llego = new Button("Llegó");
        llego.getStyleClass().add("btn-primary");
        llego.setOnAction(e -> llego());

        HBox fila = new HBox(10, buscador, comboAlumno, llego);
        fila.setAlignment(Pos.CENTER_LEFT);
        indicadorTurno.getStyleClass().add("muted");

        siguiente.setStyle("-fx-font-size:14px; -fx-font-weight:600;");
        atender.getStyleClass().add("btn-accent");
        atender.setOnAction(e -> atenderSiguiente());
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox pie = new HBox(12, siguiente, esp, atender);
        pie.setAlignment(Pos.CENTER_LEFT);

        tabla.setMinHeight(200);
        getChildren().addAll(tag, fila, indicadorTurno, tabla, pie);
        setSpacing(10);
        getStyleClass().add("panel");
        filtrarAlumnos("");
        refrescar();
    }

    /**
     * Llena el combo con la busqueda por prefijo del ABB de estudiantes (o el
     * alumno con ese codigo exacto) y preselecciona el primero.
     */
    private void filtrarAlumnos(String texto) {
        String t = texto == null ? "" : texto.trim();
        Estudiante[] encontrados;
        if (t.isEmpty()) {
            encontrados = estudiantes.listarTodos();             // inorden del ABB
        } else if (t.toUpperCase().matches("EST\\d+")) {
            Estudiante e = estudiantes.buscarPorId(t.toUpperCase());
            encontrados = e == null ? new Estudiante[0] : new Estudiante[]{e};
        } else {
            encontrados = estudiantes.buscarPorNombre(t);       // prefijo en el ABB
        }
        comboAlumno.setItems(FXCollections.observableArrayList(encontrados));
        comboAlumno.setValue(encontrados.length > 0 && !t.isEmpty() ? encontrados[0] : null);
        if (t.isEmpty()) {
            indicadorTurno.setText(encontrados.length + " alumno(s). Escribe para buscar por apellido o código.");
        } else if (encontrados.length == 0) {
            indicadorTurno.setText("Ningún alumno coincide con «" + t + "».");
        }
    }

    /** Indicador informativo: si al alumno le corresponde turno hoy segun su horario. */
    private void mostrarTurno(Estudiante e) {
        if (e == null) {
            return;
        }
        indicadorTurno.setText(e.getNombre() + " " + e.getApellido() + " · " + textoTurnoHoy(e.getId())
                + " · " + textoSaldo(suscripciones.obtenerSuscripcion(e.getId())));
    }

    private String textoTurnoHoy(String id) {
        int[] turnos = recepcion.turnosDeHoy(id);
        if (turnos.length == 0) {
            return "sin turno hoy";
        }
        if (turnos.length == 1) {
            return "turno hoy: " + MatrizHorarios.NOMBRES_TURNOS[turnos[0]];
        }
        StringBuilder sb = new StringBuilder("turnos hoy: ");   // solo la hora de inicio
        for (int i = 0; i < turnos.length; i++) {
            sb.append(i == 0 ? "" : i == turnos.length - 1 ? " y " : ", ")
                    .append(MatrizHorarios.NOMBRES_TURNOS[turnos[i]], 0, 5);
        }
        return sb.toString();
    }

    private static String textoSaldo(Suscripcion s) {
        if (s == null) {
            return "sin suscripción";
        }
        return s.getClasesRestantes() + " clase(s) · " + s.getEstado();
    }

    /** Recorre la cola (frente → final) y actualiza la tabla, el "siguiente" y el boton. */
    public final void refrescar() {
        RecepcionService.Llegada[] enFila = recepcion.filaEnOrden();
        Node[][] filas = new Node[enFila.length][];
        for (int i = 0; i < enFila.length; i++) {
            filas[i] = construirFila(i + 1, enFila[i]);
        }
        tabla.mostrar(filas);
        tabla.setContador(enFila.length + " en espera");

        RecepcionService.Llegada primero = recepcion.siguiente();   // frente (peek)
        if (primero == null) {
            siguiente.setText("La fila está vacía: no hay nadie por atender.");
            siguiente.setStyle("-fx-font-size:14px; -fx-text-fill:#8a999d;");
        } else {
            siguiente.setText("Siguiente en fila: " + nombre(primero.estudianteId()) + " (" + primero.estudianteId() + ")");
            siguiente.setStyle("-fx-font-size:14px; -fx-font-weight:600; -fx-text-fill:#0f4c5c;");
        }
        atender.setDisable(primero == null);
    }

    private Node[] construirFila(int pos, RecepcionService.Llegada l) {
        Label num = TablaGrid.celda(pos + "º", "cell-mono");
        if (pos == 1) {
            num.setStyle("-fx-text-fill:#2a9d8f; -fx-font-weight:700;");
        }
        Label alumno = TablaGrid.celda(nombre(l.estudianteId()), null);
        alumno.setStyle("-fx-font-weight:500;");
        Label id = TablaGrid.celda(l.estudianteId(), "cell-id");
        Label hora = TablaGrid.celda(l.hora().format(FMT_HORA), "cell-mono");
        Suscripcion s = suscripciones.obtenerActiva(l.estudianteId());   // consulta al AVL
        Label saldo = TablaGrid.celda(s == null ? "sin saldo" : s.getClasesRestantes() + " clases", null);
        if (s == null) {
            saldo.setStyle("-fx-text-fill:#c0634f;");
        }
        Label turno = TablaGrid.celda(textoTurnoHoy(l.estudianteId()), null);
        turno.setStyle("-fx-font-size:12.5px; -fx-text-fill:#5a6b70;");
        return new Node[]{num, alumno, id, hora, saldo, turno};
    }

    private String nombre(String id) {
        Estudiante e = estudiantes.buscarPorId(id);
        return e == null ? id : e.getNombre() + " " + e.getApellido();
    }

    private void llego() {
        Estudiante e = comboAlumno.getValue();
        if (e == null) {
            alerta(Alert.AlertType.WARNING, "Falta el alumno", "Busca y selecciona al alumno que llegó.");
            return;
        }
        if (recepcion.llega(e.getId()) == RecepcionService.ResultadoLlegada.YA_EN_FILA) {
            alerta(Alert.AlertType.INFORMATION, "Ya está en la fila",
                    e.getNombre() + " " + e.getApellido() + " ya está esperando en la recepción.");
        }
        buscador.clear();
        refrescar();
    }

    private void atenderSiguiente() {
        RecepcionService.Atencion at;
        try {
            at = recepcion.atenderSiguiente();
        } catch (RepositorioException ex) {
            alerta(Alert.AlertType.ERROR, "No se pudo registrar la asistencia", ex.getMessage());
            refrescar();
            return;
        }
        if (at == null) {
            return;
        }
        String id = at.llegada().estudianteId();
        String quien = nombre(id);
        AsistenciaService.Registro r = at.registro();
        if (r.resultado() == AsistenciaService.Resultado.REGISTRADA) {
            alerta(Alert.AlertType.INFORMATION, "Asistencia registrada",
                    quien + " fue atendido a las " + r.asistencia().getHora() + ". Le quedan "
                            + r.clasesRestantes() + " clase(s)" + (r.agotada() ? " (suscripción AGOTADA)." : "."));
        } else {
            String motivo = r.resultado() == AsistenciaService.Resultado.SIN_CLASES
                    ? "no tiene clases disponibles en su saldo"
                    : "no tiene una suscripción activa con clases";
            derivarAAbonar(id, quien, motivo);
        }
        refrescar();
        alAtender.run();
    }

    /** El alumno ya salio de la fila; se informa el motivo y se ofrece abonar. */
    private void derivarAAbonar(String id, String quien, String motivo) {
        ButtonType abonar = new ButtonType("Abonar ahora", ButtonBar.ButtonData.OK_DONE);
        ButtonType cerrar = new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert a = new Alert(Alert.AlertType.WARNING,
                quien + " " + motivo + ". Salió de la fila sin registrar asistencia; derívalo a abonar clases.",
                abonar, cerrar);
        a.setHeaderText("No se registró la asistencia");
        if (a.showAndWait().orElse(cerrar) == abonar) {
            Estudiante e = estudiantes.buscarPorId(id);
            if (e != null) {
                DialogoAbono.mostrar(e, estudiantes, suscripciones, catalogos, gestor);
            }
        }
    }

    private void alerta(Alert.AlertType tipo, String encabezado, String detalle) {
        Alert a = new Alert(tipo, detalle, ButtonType.OK);
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
