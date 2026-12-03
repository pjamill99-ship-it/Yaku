package com.yaku.ui;

import com.yaku.estructuras.ListaDobleHistorial;
import com.yaku.model.Estudiante;
import com.yaku.model.RegistroAsistencia;
import com.yaku.service.AsistenciaService;
import com.yaku.service.EstudianteService;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Panel "Historial del alumno": navega con un cursor la
 * {@link ListaDobleHistorial} de asistencias del alumno elegido.
 * Los botones ◀ / ▶ llaman a {@code retroceder()} / {@code avanzar()} (O(1)
 * gracias al doble enlace) y "Ver todo" muestra los recorridos hacia adelante
 * y hacia atras.
 */
public class HistorialAlumnoPanel extends VBox {

    private static final Locale ES_PE = new Locale("es", "PE");
    private static final DateTimeFormatter FMT_FECHA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES_PE);
    private static final DateTimeFormatter FMT_CORTA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final EstudianteService estudiantes;
    private final AsistenciaService asistencias;

    private final ComboBox<Estudiante> comboAlumno = new ComboBox<>();
    private final Label posicion = new Label();
    private final Label fecha = new Label();
    private final Label hora = new Label();
    private final Label recorridos = new Label();
    private final Button primero = new Button("⏮");
    private final Button anterior = new Button("◀ Anterior");
    private final Button siguiente = new Button("Siguiente ▶");
    private final Button ultimo = new Button("⏭");
    private final Button verTodo = new Button("Ver recorridos");

    private ListaDobleHistorial historial;

    public HistorialAlumnoPanel(EstudianteService estudiantes, AsistenciaService asistencias) {
        this.estudiantes = estudiantes;
        this.asistencias = asistencias;

        Label titulo = new Label("Historial del alumno");
        titulo.getStyleClass().add("card-title");
        Label tag = new Label("Lista doblemente enlazada");
        tag.getStyleClass().add("estructura-tag");
        HBox cabecera = new HBox(10, titulo, tag);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        comboAlumno.setPromptText("Selecciona un alumno...");
        comboAlumno.setConverter(new StringConverter<>() {
            @Override public String toString(Estudiante e) {
                return e == null ? "" : e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")";
            }
            @Override public Estudiante fromString(String s) { return null; }
        });
        comboAlumno.setPrefWidth(320);
        comboAlumno.valueProperty().addListener((o, viejo, nuevo) -> cargar(nuevo));

        fecha.setStyle("-fx-font-size:17px; -fx-font-weight:600;");
        hora.getStyleClass().add("mono");
        hora.setStyle("-fx-font-size:15px; -fx-text-fill:#2a9d8f;");
        posicion.getStyleClass().add("muted");
        VBox tarjeta = new VBox(4, posicion, fecha, hora);
        tarjeta.setMinWidth(320);

        for (Button b : new Button[]{primero, anterior, siguiente, ultimo, verTodo}) {
            b.getStyleClass().add("btn-secondary");
        }
        primero.setOnAction(e -> { historial.irAlInicio(); mostrarActual(); });
        anterior.setOnAction(e -> { historial.retroceder(); mostrarActual(); });
        siguiente.setOnAction(e -> { historial.avanzar(); mostrarActual(); });
        ultimo.setOnAction(e -> { historial.irAlFinal(); mostrarActual(); });
        verTodo.setOnAction(e -> mostrarRecorridos());

        HBox botones = new HBox(8, primero, anterior, siguiente, ultimo, verTodo);
        botones.setAlignment(Pos.CENTER_LEFT);

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox fila = new HBox(16, comboAlumno, esp, botones);
        fila.setAlignment(Pos.CENTER_LEFT);

        recorridos.getStyleClass().add("salida-recorrido");
        recorridos.setMaxWidth(Double.MAX_VALUE);
        recorridos.setVisible(false);
        recorridos.setManaged(false);

        getChildren().addAll(cabecera, fila, tarjeta, recorridos);
        setSpacing(12);
        getStyleClass().add("panel");
        refrescar();
    }

    /** Recarga la lista de alumnos (y el historial del elegido). */
    public final void refrescar() {
        Estudiante sel = comboAlumno.getValue();
        comboAlumno.setItems(FXCollections.observableArrayList(estudiantes.listarTodos()));
        Estudiante nuevoSel = null;
        if (sel != null) {
            for (Estudiante e : comboAlumno.getItems()) {
                if (e.getId().equals(sel.getId())) {
                    nuevoSel = e;
                }
            }
        }
        comboAlumno.setValue(nuevoSel);
        cargar(nuevoSel);
    }

    private void cargar(Estudiante e) {
        historial = e == null ? null : asistencias.historialDe(e.getId());
        recorridos.setVisible(false);
        recorridos.setManaged(false);
        mostrarActual();
    }

    private void mostrarActual() {
        boolean vacio = historial == null || historial.estaVacia();
        if (historial == null) {
            posicion.setText("Elige un alumno para navegar sus asistencias.");
            fecha.setText("");
            hora.setText("");
        } else if (vacio) {
            posicion.setText("Este alumno aún no registra asistencias.");
            fecha.setText("");
            hora.setText("");
        } else {
            RegistroAsistencia a = historial.actual();
            posicion.setText("Asistencia " + historial.posicionActual() + " de " + historial.tamanio()
                    + " · registro #" + a.getId());
            String f = a.getFecha().format(FMT_FECHA);
            fecha.setText(Character.toUpperCase(f.charAt(0)) + f.substring(1));
            hora.setText("Hora: " + a.getHora());
        }
        primero.setDisable(vacio || !historial.tieneAnterior());
        anterior.setDisable(vacio || !historial.tieneAnterior());
        siguiente.setDisable(vacio || !historial.tieneSiguiente());
        ultimo.setDisable(vacio || !historial.tieneSiguiente());
        verTodo.setDisable(vacio);
    }

    private void mostrarRecorridos() {
        StringBuilder sb = new StringBuilder("Adelante (cabeza → cola):  ");
        for (RegistroAsistencia a : historial.recorrerAdelante()) {
            sb.append(a.getFecha().atTime(a.getHora()).format(FMT_CORTA)).append("  ");
        }
        sb.append("\nAtrás (cola → cabeza):     ");
        for (RegistroAsistencia a : historial.recorrerAtras()) {
            sb.append(a.getFecha().atTime(a.getHora()).format(FMT_CORTA)).append("  ");
        }
        recorridos.setText(sb.toString());
        recorridos.setVisible(true);
        recorridos.setManaged(true);
    }
}
