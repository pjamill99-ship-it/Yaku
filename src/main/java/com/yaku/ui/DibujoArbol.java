package com.yaku.ui;

import com.yaku.estructuras.PosicionNodo;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;

/**
 * Dibuja un arbol binario a partir de las {@link PosicionNodo} que calcula la
 * propia estructura: X = columna inorden × separacion horizontal,
 * Y = nivel × separacion vertical. Primero se trazan las aristas (lineas del
 * centro del padre al centro del hijo) y encima los nodos.
 */
public final class DibujoArbol {

    private static final double MARGEN = 18;
    private static final double ALTO_NODO = 30;

    private DibujoArbol() {
    }

    /**
     * @param nodos     posiciones calculadas por el arbol.
     * @param anchoNodo ancho de cada nodo en pixeles.
     * @param sepX      separacion horizontal entre columnas (>= anchoNodo).
     * @param sepY      separacion vertical entre niveles.
     * @param resaltar  etiqueta del nodo a resaltar (o null).
     */
    public static Pane crear(PosicionNodo[] nodos, double anchoNodo, double sepX, double sepY,
                             String resaltar) {
        Pane lienzo = new Pane();
        lienzo.getStyleClass().add("arbol-lienzo");
        if (nodos.length == 0) {
            Label vacio = new Label("Árbol vacío");
            vacio.getStyleClass().add("muted");
            vacio.relocate(MARGEN, MARGEN);
            lienzo.getChildren().add(vacio);
            lienzo.setMinSize(220, 70);
            lienzo.setPrefSize(220, 70);
            return lienzo;
        }

        int maxCol = 0;
        int maxNivel = 0;
        for (PosicionNodo p : nodos) {
            maxCol = Math.max(maxCol, p.columna());
            maxNivel = Math.max(maxNivel, p.nivel());
        }

        // Aristas
        for (PosicionNodo p : nodos) {
            if (p.padre() >= 0) {
                PosicionNodo padre = nodos[p.padre()];
                Line l = new Line(cx(padre, anchoNodo, sepX), cy(padre, sepY) + ALTO_NODO / 2,
                        cx(p, anchoNodo, sepX), cy(p, sepY) - ALTO_NODO / 2);
                l.setStroke(javafx.scene.paint.Color.web("#9fb3b8"));
                l.setStrokeWidth(1.4);
                lienzo.getChildren().add(l);
            }
        }
        // Nodos
        for (PosicionNodo p : nodos) {
            Label n = new Label(p.etiqueta());
            n.getStyleClass().add("arbol-nodo");
            if (resaltar != null && resaltar.equalsIgnoreCase(p.etiqueta())) {
                n.getStyleClass().add("arbol-nodo-resaltado");
            }
            n.setAlignment(Pos.CENTER);
            n.setMinSize(anchoNodo, ALTO_NODO);
            n.setPrefSize(anchoNodo, ALTO_NODO);
            n.setMaxSize(anchoNodo, ALTO_NODO);
            n.relocate(cx(p, anchoNodo, sepX) - anchoNodo / 2, cy(p, sepY) - ALTO_NODO / 2);
            lienzo.getChildren().add(n);

            if (p.detalle() != null) {
                Label d = new Label(p.detalle());
                d.getStyleClass().add("arbol-detalle");
                if (p.detalle().contains("!")) {
                    d.getStyleClass().add("arbol-detalle-alerta");
                }
                d.setAlignment(Pos.CENTER);
                d.setMinWidth(anchoNodo);
                d.relocate(cx(p, anchoNodo, sepX) - anchoNodo / 2, cy(p, sepY) + ALTO_NODO / 2 + 1);
                lienzo.getChildren().add(d);
            }
        }
        double ancho = 2 * MARGEN + maxCol * sepX + anchoNodo;
        double alto = 2 * MARGEN + maxNivel * sepY + ALTO_NODO + 16;
        lienzo.setMinSize(ancho, alto);
        lienzo.setPrefSize(ancho, alto);
        lienzo.setMaxSize(ancho, alto);
        return lienzo;
    }

    private static double cx(PosicionNodo p, double anchoNodo, double sepX) {
        return MARGEN + anchoNodo / 2 + p.columna() * sepX;
    }

    private static double cy(PosicionNodo p, double sepY) {
        return MARGEN + ALTO_NODO / 2 + p.nivel() * sepY;
    }
}
