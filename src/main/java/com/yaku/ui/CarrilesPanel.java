package com.yaku.ui;

import com.yaku.estructuras.MatrizCarriles;
import com.yaku.model.Estudiante;
import com.yaku.repository.RepositorioException;
import com.yaku.service.CarrilService;
import com.yaku.service.EstudianteService;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Panel "Horario de carriles": dibuja la {@link MatrizCarriles} (6 dias x 4
 * turnos) como una grilla de botones.
 *
 * <ul>
 *   <li>Clic en una celda libre: asigna el carril al alumno elegido en el combo.</li>
 *   <li>Clic en una celda ocupada: pide confirmacion y la libera.</li>
 *   <li>La ultima columna muestra la ocupacion por dia (recorrido por filas) y
 *       la ultima fila la ocupacion por turno (recorrido por columnas).</li>
 * </ul>
 */
public class CarrilesPanel extends VBox {

    private final EstudianteService estudiantes;
    private final CarrilService carriles;

    private final ComboBox<Estudiante> comboAlumno = new ComboBox<>();
    private final GridPane grilla = new GridPane();
    private final Label resumen = new Label();

    public CarrilesPanel(EstudianteService estudiantes, CarrilService carriles) {
        this.estudiantes = estudiantes;
        this.carriles = carriles;

        Label titulo = new Label("Horario de carriles");
        titulo.getStyleClass().add("card-title");
        Label tag = new Label("Matriz String[6][4]");
        tag.getStyleClass().add("estructura-tag");
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        resumen.getStyleClass().add("muted");
        HBox cabecera = new HBox(10, titulo, tag, esp, resumen);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label ayuda = new Label("Elige un alumno y haz clic en una celda libre para reservarla; "
                + "clic en una celda ocupada para liberarla.");
        ayuda.getStyleClass().add("muted");

        comboAlumno.setPromptText("Alumno para reservar carril...");
        comboAlumno.setConverter(new StringConverter<>() {
            @Override public String toString(Estudiante e) {
                return e == null ? "" : e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")";
            }
            @Override public Estudiante fromString(String s) { return null; }
        });
        comboAlumno.setPrefWidth(320);

        grilla.setHgap(8);
        grilla.setVgap(8);

        getChildren().addAll(cabecera, ayuda, comboAlumno, grilla);
        setSpacing(12);
        getStyleClass().add("panel");
        refrescar();
    }

    /** Recarga el combo de alumnos y vuelve a dibujar la matriz. */
    public final void refrescar() {
        Estudiante seleccionado = comboAlumno.getValue();
        comboAlumno.setItems(FXCollections.observableArrayList(estudiantes.listarTodos()));
        if (seleccionado != null) {
            for (Estudiante e : comboAlumno.getItems()) {
                if (e.getId().equals(seleccionado.getId())) {
                    comboAlumno.setValue(e);
                }
            }
        }
        dibujar();
    }

    private void dibujar() {
        MatrizCarriles m = carriles.matriz();
        grilla.getChildren().clear();
        grilla.getColumnConstraints().clear();

        ColumnConstraints colDia = new ColumnConstraints(90);
        grilla.getColumnConstraints().add(colDia);
        for (int t = 0; t < MatrizCarriles.TURNOS; t++) {
            ColumnConstraints c = new ColumnConstraints(120, 150, Double.MAX_VALUE);
            c.setHgrow(Priority.ALWAYS);
            grilla.getColumnConstraints().add(c);
        }
        grilla.getColumnConstraints().add(new ColumnConstraints(80));

        // Cabecera de columnas (turnos)
        for (int t = 0; t < MatrizCarriles.TURNOS; t++) {
            Label l = new Label(MatrizCarriles.NOMBRES_TURNOS[t]);
            l.getStyleClass().add("carril-cab");
            grilla.add(l, t + 1, 0);
        }
        Label cabTotal = new Label("Ocupados");
        cabTotal.getStyleClass().add("carril-cab");
        grilla.add(cabTotal, MatrizCarriles.TURNOS + 1, 0);

        int[] porDia = m.ocupacionPorDia();
        for (int d = 0; d < MatrizCarriles.DIAS; d++) {
            Label dia = new Label(MatrizCarriles.NOMBRES_DIAS[d]);
            dia.getStyleClass().add("carril-cab");
            grilla.add(dia, 0, d + 1);
            for (int t = 0; t < MatrizCarriles.TURNOS; t++) {
                grilla.add(celda(m, d, t), t + 1, d + 1);
            }
            Label total = new Label(porDia[d] + " / " + MatrizCarriles.TURNOS);
            total.getStyleClass().add("carril-total");
            grilla.add(total, MatrizCarriles.TURNOS + 1, d + 1);
        }

        int[] porTurno = m.ocupacionPorTurno();
        Label pie = new Label("Ocupados");
        pie.getStyleClass().add("carril-cab");
        grilla.add(pie, 0, MatrizCarriles.DIAS + 1);
        for (int t = 0; t < MatrizCarriles.TURNOS; t++) {
            Label total = new Label(porTurno[t] + " / " + MatrizCarriles.DIAS);
            total.getStyleClass().add("carril-total");
            grilla.add(total, t + 1, MatrizCarriles.DIAS + 1);
        }

        int capacidad = MatrizCarriles.DIAS * MatrizCarriles.TURNOS;
        resumen.setText(m.totalOcupados() + " de " + capacidad + " carriles reservados");
    }

    private Button celda(MatrizCarriles m, int dia, int turno) {
        String id = m.consultar(dia, turno);
        Button b = new Button();
        b.getStyleClass().add("carril-celda");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setMinHeight(46);
        if (id == null) {
            b.setText("Libre");
            b.getStyleClass().add("carril-libre");
            b.setOnAction(e -> asignar(dia, turno));
        } else {
            Estudiante est = estudiantes.buscarPorId(id);
            b.setText(est == null ? id : est.getNombre() + " " + est.getApellido() + "\n" + id);
            b.getStyleClass().add("carril-ocupado");
            b.setOnAction(e -> liberar(dia, turno, b.getText().replace('\n', ' ')));
        }
        return b;
    }

    private void asignar(int dia, int turno) {
        Estudiante e = comboAlumno.getValue();
        if (e == null) {
            alerta(Alert.AlertType.WARNING, "Falta el alumno",
                    "Primero elige en la lista el alumno al que se reservará el carril.");
            return;
        }
        try {
            if (carriles.asignar(dia, turno, e.getId()) == CarrilService.ResultadoAsignacion.OCUPADO) {
                alerta(Alert.AlertType.ERROR, "Carril ocupado", "Esa celda ya está reservada.");
            }
        } catch (RepositorioException ex) {
            alerta(Alert.AlertType.ERROR, "No se pudo reservar", ex.getMessage());
        }
        dibujar();
    }

    private void liberar(int dia, int turno, String quien) {
        Alert c = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Liberar el carril del " + MatrizCarriles.NOMBRES_DIAS[dia] + " "
                        + MatrizCarriles.NOMBRES_TURNOS[turno] + " (" + quien + ")?",
                ButtonType.YES, ButtonType.NO);
        c.setHeaderText(null);
        c.setTitle("Liberar carril");
        if (c.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            carriles.liberar(dia, turno);
        } catch (RepositorioException ex) {
            alerta(Alert.AlertType.ERROR, "No se pudo liberar", ex.getMessage());
        }
        dibujar();
    }

    private void alerta(Alert.AlertType tipo, String encabezado, String detalle) {
        Alert a = new Alert(tipo, detalle, ButtonType.OK);
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
