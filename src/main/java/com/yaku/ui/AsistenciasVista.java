package com.yaku.ui;

import com.yaku.service.AsistenciaService;
import com.yaku.service.CatalogoService;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.RecepcionService;
import com.yaku.service.SuscripcionService;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Modulo de asistencias.
 *
 * Arriba la "Fila de recepcion" ({@link RecepcionPanel}, cola FIFO): toda
 * asistencia entra por la fila, en orden de llegada; no existe registro
 * directo. Debajo "Registradas hoy" ({@link AsistenciasHoyPanel}, lista
 * enlazada del dia) con orden, busqueda y anulacion.
 */
public class AsistenciasVista extends VBox {

    private final AsistenciasHoyPanel registradasHoy;

    public AsistenciasVista(EstudianteService estudiantes,
                            SuscripcionService suscripciones,
                            AsistenciaService asistencias,
                            RecepcionService recepcion,
                            CatalogoService catalogos,
                            GestorDeshacer gestor) {
        registradasHoy = new AsistenciasHoyPanel(estudiantes, suscripciones, asistencias, gestor, () -> { });
        RecepcionPanel fila = new RecepcionPanel(estudiantes, suscripciones, recepcion, catalogos, gestor,
                registradasHoy::refrescar);

        Label titulo = new Label("Asistencias");
        titulo.getStyleClass().add("h1");
        Label sub = new Label("Recepción por orden de llegada y asistencias registradas hoy");
        sub.getStyleClass().add("subtitle");
        VBox encabezado = new VBox(5, titulo, sub);

        setSpacing(0);
        getChildren().addAll(encabezado, fila, registradasHoy);
        VBox.setMargin(encabezado, new Insets(0, 0, 20, 0));
        VBox.setMargin(fila, new Insets(0, 0, 18, 0));
    }
}
