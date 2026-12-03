package com.yaku.ui;

import com.yaku.repository.RepositorioException;
import com.yaku.service.Comando;
import com.yaku.service.GestorDeshacer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Modulo "Historial": el deshacer de la academia sobre la
 * {@code PilaAcciones} (LIFO) de {@code GestorDeshacer}.
 *
 * Arriba se muestra el contenido de la pila ({@code visualizar()}: cima →
 * fondo), su tamanio y la "Proxima a deshacer" (consulta de la cima con
 * {@code peek()}). Cada accion es una tarjeta; la cima se resalta. El boton
 * Deshacer revierte la cima y la saca de la pila ({@code pop()}).
 *
 * Por que una pila: deshacer siempre revierte la accion MAS RECIENTE primero
 * (la ultima en entrar es la primera en salir).
 *
 * Acciones deshacibles: registrar, editar y eliminar alumnos, abonar clases,
 * anular asistencias y los cambios del catalogo de paquetes. La cancelacion
 * de una suscripcion no es deshacible (anula el saldo).
 */
public class HistorialVista extends VBox {

    private static final Locale ES_PE = new Locale("es", "PE");
    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FMT_DIA = DateTimeFormatter.ofPattern("d MMM", ES_PE);

    private final GestorDeshacer gestor;
    private final VBox listaCards = new VBox(9);
    private final Label contenidoPila = new Label();
    private final Label tamanioPila = new Label();
    private final Label proxima = new Label();
    private final Button deshacer = new Button("↶ Deshacer la última acción");

    public HistorialVista(GestorDeshacer gestor) {
        this.gestor = gestor;

        setSpacing(0);
        HBox encabezado = construirEncabezado();
        listaCards.setMaxWidth(640);
        VBox panelPila = construirPanelPila();
        getChildren().addAll(encabezado, panelPila, listaCards);
        VBox.setMargin(encabezado, new Insets(0, 0, 20, 0));
        VBox.setMargin(panelPila, new Insets(0, 0, 18, 0));

        refrescar();
    }

    private HBox construirEncabezado() {
        Label titulo = new Label("Historial");
        titulo.getStyleClass().add("h1");
        Label sub = new Label("Pila de acciones (LIFO) · la cima es lo próximo a deshacer");
        sub.getStyleClass().add("subtitle");
        VBox textos = new VBox(5, titulo, sub);

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);

        deshacer.getStyleClass().add("btn-primary");
        deshacer.setOnAction(e -> deshacerCima());

        HBox fila = new HBox(16, textos, esp, deshacer);
        fila.setAlignment(Pos.BOTTOM_LEFT);
        return fila;
    }

    /** Panel con el contenido de la pila en una linea (cima → fondo) y su tamanio. */
    private VBox construirPanelPila() {
        Label titulo = new Label("Contenido de la pila");
        titulo.getStyleClass().add("card-title");
        Label tag = new Label("PilaAcciones · push / pop / peek");
        tag.getStyleClass().add("estructura-tag");
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        tamanioPila.getStyleClass().add("muted");
        HBox cab = new HBox(10, titulo, tag, esp, tamanioPila);
        cab.setAlignment(Pos.CENTER_LEFT);
        contenidoPila.getStyleClass().add("salida-recorrido");
        contenidoPila.setMaxWidth(Double.MAX_VALUE);
        proxima.getStyleClass().add("muted");
        proxima.setStyle("-fx-font-size:13.5px;");
        VBox panel = new VBox(10, cab, proxima, contenidoPila);
        panel.getStyleClass().add("panel");
        panel.setMaxWidth(640);
        return panel;
    }

    private void refrescar() {
        Comando[] acciones = gestor.acciones();   // cima primero
        listaCards.getChildren().clear();
        contenidoPila.setText(gestor.visualizar());
        tamanioPila.setText("tamaño: " + gestor.cantidad());
        String cima = gestor.descripcionPendiente();   // peek()
        proxima.setText(cima == null ? "Próxima a deshacer: (ninguna)" : "Próxima a deshacer: " + cima);

        if (acciones.length == 0) {
            Label vacio = new Label("La pila está vacía: no hay acciones para deshacer.");
            vacio.getStyleClass().add("hist-empty");
            vacio.setMaxWidth(Double.MAX_VALUE);
            vacio.setAlignment(Pos.CENTER);
            listaCards.getChildren().add(vacio);
        } else {
            for (int i = 0; i < acciones.length; i++) {
                listaCards.getChildren().add(construirCard(acciones[i], i + 1, i == 0));
            }
        }
        deshacer.setDisable(!gestor.hayAcciones());
    }

    private HBox construirCard(Comando c, int numero, boolean esCima) {
        Label num = new Label(String.valueOf(numero));
        num.getStyleClass().add("hist-num");
        if (esCima) {
            num.getStyleClass().add("hist-num-top");
        }

        Label desc = new Label(c.descripcion());
        desc.getStyleClass().add("hist-desc");
        Label meta = new Label(metaTexto(c));
        meta.getStyleClass().add("hist-meta");
        VBox centro = new VBox(desc, meta);
        HBox.setHgrow(centro, Priority.ALWAYS);
        centro.setMinWidth(0);

        HBox card = new HBox(14, num, centro);
        card.getStyleClass().add("hist-row");
        card.setAlignment(Pos.CENTER_LEFT);
        if (esCima) {
            card.getStyleClass().add("hist-row-top");
            Label badge = new Label("próxima a deshacer");
            badge.getStyleClass().addAll("badge", "badge-activa");
            card.getChildren().add(badge);
        }
        return card;
    }

    /** Texto "hoy · 11:20" / "ayer · 17:04" / "8 jul · 09:50" segun el momento del comando. */
    private String metaTexto(Comando c) {
        LocalDate dia = c.momento().toLocalDate();
        LocalDate hoy = LocalDate.now();
        String etiqueta;
        if (dia.equals(hoy)) {
            etiqueta = "hoy";
        } else if (dia.equals(hoy.minusDays(1))) {
            etiqueta = "ayer";
        } else {
            etiqueta = dia.format(FMT_DIA);
        }
        return etiqueta + " · " + c.momento().format(FMT_HORA);
    }

    private void deshacerCima() {
        if (!gestor.hayAcciones()) {
            return;
        }
        try {
            gestor.deshacer();
        } catch (RepositorioException | IllegalStateException ex) {
            Alert a = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
            a.setHeaderText("No se pudo deshacer");
            a.showAndWait();
        }
        refrescar();
    }
}
