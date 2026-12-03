package com.yaku.ui;

import com.yaku.estructuras.PosicionNodo;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;

/**
 * Dibuja un arbol binario a partir de las {@link PosicionNodo} que calcula la
 * propia estructura. Y = nivel × separacion vertical. Para X se usa una
 * disposicion compacta que respeta el orden inorden: las hojas ocupan
 * posiciones consecutivas y cada nodo con dos hijos se centra sobre ellos (un
 * nodo con un solo hijo ocupa su propia posicion junto a el). Primero se
 * trazan las aristas y encima los nodos; el detalle (p. ej. el FE) va a la
 * derecha del nodo.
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

        int maxNivel = 0;
        for (PosicionNodo p : nodos) {
            maxNivel = Math.max(maxNivel, p.nivel());
        }
        double[] x = calcularX(nodos);
        double maxX = 0;
        for (double v : x) {
            maxX = Math.max(maxX, v);
        }

        // Aristas
        for (PosicionNodo p : nodos) {
            if (p.padre() >= 0) {
                PosicionNodo padre = nodos[p.padre()];
                Line l = new Line(cx(x[p.padre()], anchoNodo, sepX), cy(padre, sepY) + ALTO_NODO / 2,
                        cx(x[indice(nodos, p)], anchoNodo, sepX), cy(p, sepY) - ALTO_NODO / 2);
                l.setStroke(javafx.scene.paint.Color.web("#9fb3b8"));
                l.setStrokeWidth(1.4);
                lienzo.getChildren().add(l);
            }
        }
        // Nodos
        for (int i = 0; i < nodos.length; i++) {
            PosicionNodo p = nodos[i];
            double cxp = cx(x[i], anchoNodo, sepX);
            Label n = new Label(p.etiqueta());
            n.getStyleClass().add("arbol-nodo");
            if (resaltar != null && resaltar.equalsIgnoreCase(p.etiqueta())) {
                n.getStyleClass().add("arbol-nodo-resaltado");
            }
            n.setAlignment(Pos.CENTER);
            n.setMinSize(anchoNodo, ALTO_NODO);
            n.setPrefSize(anchoNodo, ALTO_NODO);
            n.setMaxSize(anchoNodo, ALTO_NODO);
            n.relocate(cxp - anchoNodo / 2, cy(p, sepY) - ALTO_NODO / 2);
            lienzo.getChildren().add(n);

            if (p.detalle() != null) {
                Label d = new Label(p.detalle());
                d.getStyleClass().add("arbol-detalle");
                if (p.detalle().contains("!")) {
                    d.getStyleClass().add("arbol-detalle-alerta");
                }
                d.relocate(cxp + anchoNodo / 2 + 3, cy(p, sepY) - 8);
                lienzo.getChildren().add(d);
            }
        }
        double ancho = 2 * MARGEN + maxX * sepX + anchoNodo + 40;
        double alto = 2 * MARGEN + maxNivel * sepY + ALTO_NODO + 16;
        lienzo.setMinSize(ancho, alto);
        lienzo.setPrefSize(ancho, alto);
        lienzo.setMaxSize(ancho, alto);
        return lienzo;
    }

    private static double cx(double x, double anchoNodo, double sepX) {
        return MARGEN + anchoNodo / 2 + x * sepX;
    }

    private static int indice(PosicionNodo[] nodos, PosicionNodo p) {
        for (int i = 0; i < nodos.length; i++) {
            if (nodos[i] == p) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Posicion horizontal (en "ranuras") de cada nodo. Se reconstruyen los
     * hijos con el indice del padre (el hijo izquierdo es el de menor columna
     * inorden) y se recorre el arbol en inorden con un contador de ranuras.
     */
    private static double[] calcularX(PosicionNodo[] nodos) {
        int n = nodos.length;
        int[] izq = new int[n];
        int[] der = new int[n];
        for (int i = 0; i < n; i++) {
            izq[i] = -1;
            der[i] = -1;
        }
        int raiz = 0;
        for (int i = 0; i < n; i++) {
            int p = nodos[i].padre();
            if (p < 0) {
                raiz = i;
            } else if (nodos[i].columna() < nodos[p].columna()) {
                izq[p] = i;
            } else {
                der[p] = i;
            }
        }
        double[] x = new double[n];
        ubicar(raiz, izq, der, x, new double[1]);
        return x;
    }

    private static void ubicar(int i, int[] izq, int[] der, double[] x, double[] ranura) {
        if (izq[i] >= 0 && der[i] >= 0) {
            ubicar(izq[i], izq, der, x, ranura);
            ubicar(der[i], izq, der, x, ranura);
            x[i] = (x[izq[i]] + x[der[i]]) / 2;
        } else if (izq[i] >= 0) {
            ubicar(izq[i], izq, der, x, ranura);
            x[i] = ranura[0]++;
        } else if (der[i] >= 0) {
            x[i] = ranura[0]++;
            ubicar(der[i], izq, der, x, ranura);
        } else {
            x[i] = ranura[0]++;
        }
    }

    private static double cy(PosicionNodo p, double sepY) {
        return MARGEN + ALTO_NODO / 2 + p.nivel() * sepY;
    }
}
