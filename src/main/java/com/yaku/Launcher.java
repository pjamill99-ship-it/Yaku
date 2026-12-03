package com.yaku;

import com.yaku.ui.AppFX;

/**
 * Punto de entrada del jar ejecutable.
 *
 * Una clase que extiende {@code javafx.application.Application} no puede ser
 * el {@code Main-Class} de un jar "classpath" (la JVM exige que JavaFX venga
 * como modulo y aborta con "faltan componentes de JavaFX runtime"). Este
 * lanzador NO extiende {@code Application}: solo delega en {@link AppFX#main},
 * con lo que el jar abre directamente la interfaz grafica.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        AppFX.main(args);
    }
}
