package com.yaku.ui;

import com.yaku.estructuras.ArbolAVLSuscripciones;
import com.yaku.model.Estudiante;
import com.yaku.model.Suscripcion;
import com.yaku.repository.ISuscripcionRepository;
import com.yaku.service.EstudianteService;
import com.yaku.service.SuscripcionService;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Seccion plegable "Indice de saldos (AVL)" de la pantalla Suscripciones.
 *
 * Muestra el {@link ArbolAVLSuscripciones} que usa la recepcion para consultar
 * saldos (clave = codigo de alumno): el arbol dibujado con el factor de
 * equilibrio de cada nodo, su altura y el registro de rotaciones. "Reconstruir
 * indice" vuelve a cargarlo con las suscripciones reales en el orden elegido
 * (codigo ascendente, descendente o por fecha de inicio) para comparar las
 * rotaciones que provoca cada secuencia de insercion. "Consultar saldo" hace la
 * misma busqueda O(log n) que la recepcion y resalta el nodo encontrado.
 */
public class IndiceSaldosPanel extends TitledPane {

    private static final String[] ORDENES =
            {"Por código ascendente", "Por código descendente", "Por fecha de inicio"};

    private final SuscripcionService suscripciones;
    private final EstudianteService estudiantes;

    private final ComboBox<String> comboOrden = new ComboBox<>();
    private final TextField campoCodigo = new TextField();
    private final Label estadisticas = new Label();
    private final Label resultado = new Label();
    private final Label log = new Label();
    private final ScrollPane lienzo = new ScrollPane();
    private String resaltado;

    public IndiceSaldosPanel(SuscripcionService suscripciones, EstudianteService estudiantes) {
        this.suscripciones = suscripciones;
        this.estudiantes = estudiantes;
        setText("Índice de saldos (AVL) · clave = código de alumno");
        setExpanded(false);
        setAnimated(false);
        getStyleClass().add("seccion-plegable");

        Label ayuda = new Label("La recepción consulta el saldo de cada alumno en este árbol AVL. Los códigos son "
                + "correlativos (se insertan en orden ascendente): un ABB común degeneraría en una lista, el AVL "
                + "se mantiene balanceado con rotaciones. Cada nodo muestra su FE = h(izq) − h(der).");
        ayuda.getStyleClass().add("muted");
        ayuda.setWrapText(true);

        comboOrden.getItems().addAll(ORDENES);
        comboOrden.getSelectionModel().selectFirst();
        Button reconstruir = new Button("Reconstruir índice");
        reconstruir.getStyleClass().add("btn-secondary");
        reconstruir.setOnAction(e -> reconstruir());

        campoCodigo.setPromptText("Código (EST001)");
        campoCodigo.setPrefWidth(140);
        campoCodigo.setOnAction(e -> consultar());
        Button consultar = new Button("Consultar saldo");
        consultar.getStyleClass().add("btn-secondary");
        consultar.setOnAction(e -> consultar());

        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox controles = new HBox(10, new Label("Orden de carga:"), comboOrden, reconstruir, esp,
                campoCodigo, consultar);
        controles.setAlignment(Pos.CENTER_LEFT);

        estadisticas.getStyleClass().add("muted");
        resultado.getStyleClass().add("salida-recorrido");
        resultado.setMaxWidth(Double.MAX_VALUE);
        resultado.setText("Ingresa un código para consultar su saldo en el índice.");

        lienzo.setPrefViewportHeight(300);
        lienzo.setFitToHeight(true);
        lienzo.getStyleClass().add("arbol-scroll");

        Label tituloLog = new Label("Registro de rotaciones");
        tituloLog.getStyleClass().add("section-label");
        log.getStyleClass().add("salida-recorrido");
        log.setMaxWidth(Double.MAX_VALUE);
        log.setWrapText(true);

        VBox contenido = new VBox(12, ayuda, controles, estadisticas, lienzo, resultado, tituloLog, log);
        setContent(contenido);
        refrescar();
    }

    /** Vuelve a dibujar el arbol, sus estadisticas y el registro de rotaciones. */
    public final void refrescar() {
        ArbolAVLSuscripciones avl = suscripciones.indiceSaldos();
        estadisticas.setText("nodos: " + avl.tamanio() + " · altura: " + avl.altura()
                + " · " + (avl.estaBalanceado() ? "balanceado ✔ (|FE| ≤ 1 en todos los nodos)" : "DESBALANCEADO"));
        lienzo.setContent(DibujoArbol.crear(avl.dibujar(), 64, 112, 64, resaltado));

        String[] rotaciones = avl.logRotaciones();
        if (rotaciones.length == 0) {
            log.setText("(sin rotaciones)");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < rotaciones.length; i++) {
                sb.append(i + 1).append(". ").append(rotaciones[i]).append(i < rotaciones.length - 1 ? "\n" : "");
            }
            log.setText(sb.toString());
        }
    }

    private void reconstruir() {
        ISuscripcionRepository.Orden orden = switch (comboOrden.getSelectionModel().getSelectedIndex()) {
            case 1 -> ISuscripcionRepository.Orden.CODIGO_DESCENDENTE;
            case 2 -> ISuscripcionRepository.Orden.FECHA_INICIO;
            default -> ISuscripcionRepository.Orden.CODIGO_ASCENDENTE;
        };
        int rotaciones = suscripciones.reconstruirIndice(orden);
        resaltado = null;
        resultado.setText("Índice reconstruido " + comboOrden.getValue().toLowerCase()
                + ": " + suscripciones.indiceSaldos().tamanio() + " inserciones y " + rotaciones + " rotación(es).");
        refrescar();
    }

    private void consultar() {
        String codigo = campoCodigo.getText().trim().toUpperCase();
        if (codigo.isEmpty()) {
            return;
        }
        Suscripcion s = suscripciones.obtenerSuscripcion(codigo);   // busqueda O(log n) en el AVL
        if (s == null) {
            resaltado = null;
            resultado.setText(codigo + ": no está en el índice (el alumno no tiene suscripción).");
        } else {
            resaltado = codigo;
            Estudiante e = estudiantes.buscarPorId(codigo);
            String nombre = e == null ? codigo : e.getNombre() + " " + e.getApellido() + " (" + codigo + ")";
            resultado.setText(nombre + " · saldo: " + s.getClasesRestantes() + " clase(s) · estado: "
                    + s.getEstado() + " · FE del nodo: " + suscripciones.indiceSaldos().factorEquilibrio(codigo));
        }
        refrescar();
    }
}
