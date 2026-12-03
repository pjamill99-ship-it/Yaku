package com.yaku.ui;

import com.yaku.estructuras.ListaDobleHistorial;
import com.yaku.model.Estudiante;
import com.yaku.model.RegistroAsistencia;
import com.yaku.service.AsistenciaService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Dialogo "Historial" de un alumno (accion por fila de Estudiantes).
 *
 * Carga TODAS sus asistencias en una {@link ListaDobleHistorial} y muestra la
 * asistencia bajo el cursor: fecha, hora y "clase k de N" (N = clases
 * abonadas). "◀ Anterior" y "Siguiente ▶" mueven el cursor por los enlaces
 * {@code anterior}/{@code siguiente} en O(1); "Primera" y "Última" lo llevan a
 * la cabeza y a la cola. Debajo, el recorrido completo de la lista con la
 * posicion actual resaltada.
 */
public final class DialogoHistorial {

    private static final Locale ES_PE = new Locale("es", "PE");
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES_PE);
    private static final DateTimeFormatter FMT_CORTA = DateTimeFormatter.ofPattern("dd/MM");

    private DialogoHistorial() {
    }

    public static void mostrar(Estudiante e, AsistenciaService asistencias) {
        ListaDobleHistorial lista = asistencias.historialDe(e.getId());
        AsistenciaService.ResumenHistorial resumen = asistencias.resumen(lista);

        Label tag = new Label("Lista doblemente enlazada · cursor");
        tag.getStyleClass().add("estructura-tag");

        Label posicion = new Label();
        posicion.getStyleClass().add("muted");
        Label fecha = new Label();
        fecha.setStyle("-fx-font-size:18px; -fx-font-weight:600;");
        Label hora = new Label();
        hora.setStyle("-fx-font-size:15px; -fx-text-fill:#2a9d8f; -fx-font-family:monospace;");
        Label clase = new Label();
        clase.setStyle("-fx-font-size:13.5px; -fx-text-fill:#0f4c5c; -fx-font-weight:600;");
        VBox tarjeta = new VBox(5, posicion, fecha, hora, clase);
        tarjeta.getStyleClass().add("panel");
        tarjeta.setPadding(new Insets(16));
        tarjeta.setMinHeight(130);

        Button primera = new Button("⏮ Primera");
        Button anterior = new Button("◀ Anterior");
        Button siguiente = new Button("Siguiente ▶");
        Button ultima = new Button("Última ⏭");
        siguiente.getStyleClass().add("btn-primary");
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox botones = new HBox(8, primera, anterior, esp, siguiente, ultima);
        botones.setAlignment(Pos.CENTER_LEFT);

        FlowPane recorrido = new FlowPane(6, 6);
        recorrido.setPrefWrapLength(560);

        Label resumenTxt = new Label("Total de asistencias: " + resumen.asistencias()
                + "   ·   Clases abonadas: " + resumen.clasesAbonadas()
                + "   ·   Saldo actual: " + resumen.saldo());
        resumenTxt.setStyle("-fx-font-weight:600;");

        Runnable pintar = () -> {
            RegistroAsistencia r = lista.actual();
            if (r == null) {
                posicion.setText("Sin asistencias registradas");
                fecha.setText("Este alumno aún no tiene asistencias.");
                hora.setText("");
                clase.setText("");
            } else {
                posicion.setText("Asistencia " + lista.posicionActual() + " de " + lista.tamanio());
                String f = r.getFecha().format(FMT_FECHA);
                fecha.setText(Character.toUpperCase(f.charAt(0)) + f.substring(1));
                hora.setText(r.getHora().toString());
                clase.setText("Clase n.º " + lista.posicionActual() + " de " + resumen.clasesAbonadas() + " abonadas");
            }
            primera.setDisable(!lista.tieneAnterior());
            anterior.setDisable(!lista.tieneAnterior());
            siguiente.setDisable(!lista.tieneSiguiente());
            ultima.setDisable(!lista.tieneSiguiente());
            // Recorrido de la cabeza a la cola; se resalta el nodo bajo el cursor.
            recorrido.getChildren().clear();
            RegistroAsistencia[] todos = lista.recorrerAdelante();
            for (int i = 0; i < todos.length; i++) {
                Label chip = new Label(todos[i].getFecha().format(FMT_CORTA));
                chip.setStyle(i + 1 == lista.posicionActual()
                        ? "-fx-background-color:#0f4c5c; -fx-text-fill:white; -fx-padding:3 8; -fx-background-radius:10;"
                        : "-fx-background-color:#eef2f3; -fx-text-fill:#5a6b70; -fx-padding:3 8; -fx-background-radius:10;");
                recorrido.getChildren().add(chip);
            }
        };
        primera.setOnAction(ev -> { lista.irAlInicio(); pintar.run(); });
        anterior.setOnAction(ev -> { lista.retroceder(); pintar.run(); });
        siguiente.setOnAction(ev -> { lista.avanzar(); pintar.run(); });
        ultima.setOnAction(ev -> { lista.irAlFinal(); pintar.run(); });
        pintar.run();

        Label cabRecorrido = new Label("Recorrido (cabeza → cola)");
        cabRecorrido.getStyleClass().add("muted");
        VBox contenido = new VBox(12, tag, tarjeta, botones, cabRecorrido, recorrido, resumenTxt);
        contenido.setPadding(new Insets(8, 4, 4, 4));
        contenido.setPrefWidth(600);

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Historial de " + e.getNombre() + " " + e.getApellido());
        d.setHeaderText("Historial de asistencias · " + e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")");
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        d.getDialogPane().setContent(contenido);
        d.showAndWait();
    }
}
