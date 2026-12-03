package com.yaku.ui;

import com.yaku.estructuras.CatalogoPaquetes;
import com.yaku.model.Estudiante;
import com.yaku.model.Paquete;
import com.yaku.model.Suscripcion;
import com.yaku.service.CatalogoService;
import com.yaku.service.Comando;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.SuscripcionService;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.util.Locale;

/**
 * Dialogo "Abonar clases", compartido por Suscripciones e Inicio
 * (renovaciones pendientes) y por la recepcion (alumno derivado a abonar).
 *
 * Sus opciones salen del RECORRIDO del arreglo {@link CatalogoPaquetes}; el
 * paquete con el menor precio por clase (comparacion lineal del arreglo) se
 * marca con ★, y "Buscar" localiza un paquete por su cantidad de clases con
 * la busqueda secuencial del arreglo.
 */
public final class DialogoAbono {

    private static final Locale ES_PE = new Locale("es", "PE");

    private DialogoAbono() {
    }

    /**
     * Muestra el dialogo y, si se confirma, abona las clases.
     * @param fijo alumno preseleccionado (no editable), o null para elegirlo.
     * @return true si se abono.
     */
    public static boolean mostrar(Estudiante fijo, EstudianteService estudiantes,
                                  SuscripcionService suscripciones, CatalogoService catalogos,
                                  GestorDeshacer gestor) {
        Estudiante[] alumnos = estudiantes.listarTodos();
        if (fijo == null && alumnos.length == 0) {
            alerta(Alert.AlertType.ERROR, "Sin alumnos", "Primero registra un alumno en la pestaña Estudiantes.");
            return false;
        }

        ComboBox<Estudiante> comboAlumno = new ComboBox<>(FXCollections.observableArrayList(alumnos));
        comboAlumno.setConverter(new StringConverter<>() {
            @Override public String toString(Estudiante e) {
                return e == null ? "" : e.getNombre() + " " + e.getApellido() + " (" + e.getId() + ")";
            }
            @Override public Estudiante fromString(String s) { return null; }
        });
        comboAlumno.setMaxWidth(Double.MAX_VALUE);
        Label saldo = new Label();
        saldo.getStyleClass().add("muted");
        comboAlumno.valueProperty().addListener((o, ov, nv) -> saldo.setText(textoSaldo(suscripciones, nv)));
        if (fijo != null) {
            comboAlumno.setValue(fijo);
            comboAlumno.setDisable(true);
        }

        // Opciones: recorrido del arreglo del catalogo; ★ en el mejor precio por clase.
        CatalogoPaquetes catalogo = catalogos.catalogo();
        Paquete[] paquetes = catalogo.recorrer();
        int mejor = catalogo.indiceMejorPrecio();
        ComboBox<String> comboPaquete = new ComboBox<>();
        for (int i = 0; i < paquetes.length; i++) {
            Paquete p = paquetes[i];
            comboPaquete.getItems().add((i == mejor ? "★ " : "") + p.nombre() + " — " + p.clases() + " clases · "
                    + String.format(ES_PE, "S/ %.2f (S/ %.2f por clase)", p.precio(), CatalogoPaquetes.precioPorClase(p))
                    + (i == mejor ? " · mejor precio por clase" : ""));
        }
        comboPaquete.getItems().add(String.format(ES_PE, "Personalizado… (S/ %.2f por clase)", Paquete.PRECIO_POR_CLASE));
        comboPaquete.getSelectionModel().select(mejor >= 0 ? mejor : 0);
        comboPaquete.setMaxWidth(Double.MAX_VALUE);

        TextField campoClases = new TextField();
        campoClases.setPromptText("N.º de clases");
        campoClases.setDisable(paquetes.length > 0);
        comboPaquete.valueProperty().addListener((o, ov, nv) ->
                campoClases.setDisable(comboPaquete.getSelectionModel().getSelectedIndex() != paquetes.length));

        // Busqueda secuencial en el arreglo por cantidad de clases.
        TextField campoBuscar = new TextField();
        campoBuscar.setPromptText("Clases");
        campoBuscar.setPrefWidth(80);
        Label resultadoBusqueda = new Label();
        resultadoBusqueda.getStyleClass().add("muted");
        Button buscar = new Button("Buscar paquete");
        buscar.getStyleClass().add("btn-secondary");
        buscar.setOnAction(e -> {
            try {
                int clases = Integer.parseInt(campoBuscar.getText().trim());
                int i = catalogo.buscarPorClases(clases);
                if (i == -1) {
                    resultadoBusqueda.setText("No hay un paquete de " + clases + " clases.");
                } else {
                    comboPaquete.getSelectionModel().select(i);
                    resultadoBusqueda.setText("Encontrado en la posición " + i + " del catálogo.");
                }
            } catch (NumberFormatException ex) {
                resultadoBusqueda.setText("Ingresa un número de clases.");
            }
        });

        GridPane grilla = new GridPane();
        grilla.setHgap(10);
        grilla.setVgap(10);
        grilla.setPadding(new Insets(16));
        grilla.addRow(0, new Label("Alumno:"), comboAlumno);
        grilla.add(saldo, 1, 1);
        grilla.addRow(2, new Label("Paquete:"), comboPaquete);
        grilla.addRow(3, new Label("Buscar:"), new HBox(8, campoBuscar, buscar, resultadoBusqueda));
        grilla.addRow(4, new Label("Clases:"), campoClases);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Abonar clases");
        dialogo.setHeaderText(fijo == null ? "Abonar clases a un alumno"
                : "Abonar clases a " + fijo.getNombre() + " " + fijo.getApellido());
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialogo.getDialogPane().setContent(grilla);
        dialogo.getDialogPane().setPrefWidth(640);
        if (dialogo.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return false;
        }

        Estudiante alumno = comboAlumno.getValue();
        if (alumno == null) {
            alerta(Alert.AlertType.ERROR, "Falta el alumno", "Selecciona un alumno.");
            return false;
        }
        int idx = comboPaquete.getSelectionModel().getSelectedIndex();
        Paquete elegido;
        if (idx >= 0 && idx < paquetes.length) {
            elegido = paquetes[idx];
        } else {
            try {
                int clases = Integer.parseInt(campoClases.getText().trim());
                if (clases <= 0) {
                    throw new NumberFormatException();
                }
                elegido = Paquete.personalizado(clases);
            } catch (NumberFormatException ex) {
                alerta(Alert.AlertType.ERROR, "Cantidad inválida", "Ingresa un número de clases mayor que 0.");
                return false;
            }
        }
        SuscripcionService.Abono abono = suscripciones.registrarAbono(alumno.getId(), elegido.clases());
        gestor.registrar(new Comando("Abono de " + elegido.clases() + " clases a " + alumno.getId(),
                () -> suscripciones.deshacerAbono(abono)));
        Suscripcion s = abono.suscripcion();
        alerta(Alert.AlertType.INFORMATION, "Clases abonadas",
                alumno.getNombre() + " " + alumno.getApellido() + ": +" + elegido.clases() + " clases ("
                        + elegido.nombre() + "). Saldo actual: " + s.getClasesRestantes() + " clases.");
        return true;
    }

    private static String textoSaldo(SuscripcionService suscripciones, Estudiante e) {
        if (e == null) {
            return "";
        }
        Suscripcion s = suscripciones.obtenerSuscripcion(e.getId());   // consulta al AVL
        return s == null ? "Sin suscripción: se creará con este abono."
                : "Saldo actual: " + s.getClasesRestantes() + " clases · " + s.getEstado();
    }

    private static void alerta(Alert.AlertType tipo, String encabezado, String detalle) {
        Alert a = new Alert(tipo, detalle, ButtonType.OK);
        a.setHeaderText(encabezado);
        a.showAndWait();
    }
}
