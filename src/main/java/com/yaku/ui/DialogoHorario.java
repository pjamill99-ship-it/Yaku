package com.yaku.ui;

import com.yaku.estructuras.MatrizHorarios;
import com.yaku.model.Estudiante;
import com.yaku.repository.RepositorioException;
import com.yaku.service.HorarioService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/**
 * Dialogo "Horario" de un alumno (accion por fila de Estudiantes): grilla 6x4
 * de casillas, una por celda de la {@link MatrizHorarios}. Cada casilla indica
 * los cupos libres de esa celda ({@code CUPOS_POR_TURNO − ocupados}) y se
 * bloquea si la celda esta llena y el alumno no estaba en ella. La matriz se
 * recalcula desde la BD al abrir y al guardar.
 */
public final class DialogoHorario {

    private DialogoHorario() {
    }

    /** @return true si se guardo un cambio. */
    public static boolean mostrar(Estudiante e, HorarioService horarios) {
        horarios.recalcular();
        MatrizHorarios m = horarios.matriz();
        boolean[][] actual = horarios.horarioDe(e.getId());
        CheckBox[][] casillas = new CheckBox[MatrizHorarios.DIAS][MatrizHorarios.TURNOS];

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.setPadding(new Insets(16));
        for (int t = 0; t < MatrizHorarios.TURNOS; t++) {
            Label cab = new Label(MatrizHorarios.NOMBRES_TURNOS[t]);
            cab.getStyleClass().add("carril-cab");
            g.add(cab, t + 1, 0);
        }
        for (int d = 0; d < MatrizHorarios.DIAS; d++) {
            Label dia = new Label(MatrizHorarios.NOMBRES_DIAS[d]);
            dia.getStyleClass().add("carril-cab");
            g.add(dia, 0, d + 1);
            for (int t = 0; t < MatrizHorarios.TURNOS; t++) {
                // Si el alumno ya esta en la celda, su propio cupo cuenta como disponible para el.
                int libres = m.libres(d, t);
                CheckBox cb = new CheckBox(libres + " libre" + (libres == 1 ? "" : "s"));
                cb.setSelected(actual[d][t]);
                cb.setDisable(!actual[d][t] && m.estaLlena(d, t));
                if (m.estaLlena(d, t)) {
                    cb.setText("lleno");
                    cb.setStyle("-fx-text-fill:#c0634f;");
                }
                casillas[d][t] = cb;
                g.add(cb, t + 1, d + 1);
            }
        }
        Label ayuda = new Label("Marca los turnos semanales del alumno. Cada turno tiene "
                + MatrizHorarios.CUPOS_POR_TURNO + " cupos (carriles); los turnos llenos se bloquean.");
        ayuda.getStyleClass().add("muted");
        ayuda.setWrapText(true);
        VBox contenido = new VBox(8, ayuda, g);
        contenido.setAlignment(Pos.TOP_LEFT);
        contenido.setPrefWidth(620);

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Horario de " + e.getNombre() + " " + e.getApellido());
        d.setHeaderText("Horario semanal · " + e.getId());
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.getDialogPane().setContent(contenido);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return false;
        }
        boolean[][] nuevo = new boolean[MatrizHorarios.DIAS][MatrizHorarios.TURNOS];
        for (int di = 0; di < MatrizHorarios.DIAS; di++) {
            for (int t = 0; t < MatrizHorarios.TURNOS; t++) {
                nuevo[di][t] = casillas[di][t].isSelected();
            }
        }
        try {
            HorarioService.Guardado g2 = horarios.guardarHorario(e.getId(), nuevo);
            if (g2.resultado() == HorarioService.Resultado.CELDA_LLENA) {
                Alert a = new Alert(Alert.AlertType.ERROR, "El turno " + MatrizHorarios.NOMBRES_DIAS[g2.dia()] + " "
                        + MatrizHorarios.NOMBRES_TURNOS[g2.turno()] + " se llenó mientras editabas. No se guardó el horario.",
                        ButtonType.OK);
                a.setHeaderText("Turno lleno");
                a.showAndWait();
                return false;
            }
            return true;
        } catch (RepositorioException ex) {
            Alert a = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
            a.setHeaderText("No se pudo guardar el horario");
            a.showAndWait();
            return false;
        }
    }
}
