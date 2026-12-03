package com.yaku;

import com.yaku.db.ConexionDB;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Carga datos de demostracion en la base H2 local (./data/yaku).
 *
 * Inserta 10 alumnos con sus suscripciones en estados variados (activas con
 * saldo alto/bajo, agotada, cancelada y uno sin suscripcion), asistencias de
 * hoy, un historial de asistencias de dias anteriores y reservas de carriles,
 * de forma que todas las pantallas y estructuras se vean pobladas:
 * <ul>
 *   <li>ListaEnlazadaAsistencias: asistencias de hoy insertadas en desorden de
 *       hora (el servicio las ordena con su ordenamiento por insercion).</li>
 *   <li>ListaDobleHistorial: varios dias de asistencias por alumno.</li>
 *   <li>MatrizCarriles: reservas repartidas en la semana.</li>
 *   <li>ColaPrioridadRenovaciones: suscripciones con 0..3 clases.</li>
 *   <li>ArbolAVLSuscripciones: 9 suscripciones (ids consecutivos, el caso
 *       que mas rotaciones provoca).</li>
 *   <li>ABB de estudiantes, catalogo y arbol de programas: los cargan los
 *       servicios al iniciar.</li>
 * </ul>
 *
 * OJO: primero BORRA los datos existentes (estudiantes/suscripciones/
 * asistencias/carriles) para dejar un estado limpio y predecible. Ejecutar con:
 *
 *   mvn -q compile exec:java@seed
 */
public class SeedDemo {

    // id, nombre, apellido, telefono
    private static final String[][] ALUMNOS = {
            {"EST001", "Mateo",     "Quispe",    "+51 987 654 321"},
            {"EST002", "Valentina", "Rojas",     "+51 954 118 902"},
            {"EST003", "Diego",     "Fernández", "+51 921 447 655"},
            {"EST004", "Camila",    "Torres",    "+51 998 210 774"},
            {"EST005", "Sebastián", "Vargas",    "+51 936 552 108"},
            {"EST006", "Luciana",   "Castro",    "+51 942 883 019"},
            {"EST007", "Thiago",    "Mendoza",   "+51 915 706 244"},
            {"EST008", "Isabella",  "Ríos",      "+51 967 330 581"},
            {"EST009", "Adriano",   "Salazar",   "+51 903 619 470"},
            {"EST010", "Antonella", "Chávez",    "+51 989 002 156"},
    };

    // estudiante_id, clases_restantes, estado, fecha_inicio
    private static final Object[][] SUSCRIPCIONES = {
            {"EST001",  8, "ACTIVA",    "2026-05-14"},
            {"EST002",  2, "ACTIVA",    "2026-06-02"},
            {"EST003", 24, "ACTIVA",    "2026-04-20"},
            {"EST004",  0, "AGOTADA",   "2026-03-11"},
            {"EST005",  3, "ACTIVA",    "2026-06-18"},
            {"EST006", 15, "ACTIVA",    "2026-05-30"},
            {"EST007",  0, "CANCELADA", "2026-02-08"},
            {"EST008",  1, "ACTIVA",    "2026-06-25"},
            {"EST009", 11, "ACTIVA",    "2026-05-05"},
            // EST010 (Antonella) queda SIN suscripcion a proposito.
    };

    // estudiante_id, hora (fecha = hoy). Se insertan en desorden de hora a
    // proposito: la lista enlazada del servicio las ordena por hora.
    private static final String[][] ASISTENCIAS_HOY = {
            {"EST009", "10:30"},
            {"EST003", "08:15"},
            {"EST006", "11:45"},
            {"EST001", "09:02"},
    };

    // estudiante_id, dias atras, hora: historial para la lista doble.
    private static final Object[][] ASISTENCIAS_PASADAS = {
            {"EST001", 9, "09:00"}, {"EST001", 7, "09:05"}, {"EST001", 5, "08:58"},
            {"EST001", 2, "09:10"},
            {"EST002", 6, "17:00"}, {"EST002", 3, "17:15"},
            {"EST003", 8, "08:10"}, {"EST003", 6, "08:20"}, {"EST003", 4, "08:05"},
            {"EST003", 1, "08:12"},
            {"EST004", 12, "16:00"}, {"EST004", 10, "16:05"},
            {"EST005", 4, "18:30"},
            {"EST006", 3, "11:40"}, {"EST006", 1, "11:50"},
            {"EST007", 20, "07:30"},
            {"EST008", 2, "19:00"},
            {"EST009", 5, "10:25"}, {"EST009", 2, "10:35"},
    };

    // dia (0 = lunes .. 5 = sabado), turno (0..3), estudiante_id
    private static final Object[][] CARRILES = {
            {0, 0, "EST003"}, {0, 1, "EST001"}, {0, 3, "EST005"},
            {1, 2, "EST006"}, {1, 3, "EST002"},
            {2, 0, "EST003"}, {2, 1, "EST009"},
            {3, 1, "EST001"}, {3, 2, "EST006"},
            {4, 0, "EST008"}, {4, 3, "EST005"},
            {5, 1, "EST009"},
    };

    public static void main(String[] args) throws Exception {
        Connection conn = ConexionDB.getInstancia().getConexion();  // crea el esquema si no existe

        try (Statement st = conn.createStatement()) {
            st.execute("DELETE FROM carriles");
            st.execute("DELETE FROM asistencias");
            st.execute("DELETE FROM suscripciones");
            st.execute("DELETE FROM estudiantes");
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO estudiantes (id, nombre, apellido, telefono) VALUES (?, ?, ?, ?)")) {
            for (String[] a : ALUMNOS) {
                ps.setString(1, a[0]);
                ps.setString(2, a[1]);
                ps.setString(3, a[2]);
                ps.setString(4, a[3]);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO suscripciones (estudiante_id, clases_restantes, fecha_inicio, estado) "
                        + "VALUES (?, ?, ?, ?)")) {
            for (Object[] s : SUSCRIPCIONES) {
                ps.setString(1, (String) s[0]);
                ps.setInt(2, (Integer) s[1]);
                ps.setDate(3, Date.valueOf(LocalDate.parse((String) s[3])));
                ps.setString(4, (String) s[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO asistencias (estudiante_id, fecha, hora) VALUES (?, ?, ?)")) {
            for (Object[] a : ASISTENCIAS_PASADAS) {
                ps.setString(1, (String) a[0]);
                ps.setDate(2, Date.valueOf(LocalDate.now().minusDays((Integer) a[1])));
                ps.setTime(3, Time.valueOf(LocalTime.parse((String) a[2])));
                ps.addBatch();
            }
            Date hoy = Date.valueOf(LocalDate.now());
            for (String[] a : ASISTENCIAS_HOY) {
                ps.setString(1, a[0]);
                ps.setDate(2, hoy);
                ps.setTime(3, Time.valueOf(LocalTime.parse(a[1])));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO carriles (dia, turno, estudiante_id) VALUES (?, ?, ?)")) {
            for (Object[] c : CARRILES) {
                ps.setInt(1, (Integer) c[0]);
                ps.setInt(2, (Integer) c[1]);
                ps.setString(3, (String) c[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        System.out.printf(
                "Datos de demostracion cargados: %d alumnos, %d suscripciones, %d asistencias de hoy, "
                        + "%d asistencias anteriores y %d carriles reservados.%n",
                ALUMNOS.length, SUSCRIPCIONES.length, ASISTENCIAS_HOY.length,
                ASISTENCIAS_PASADAS.length, CARRILES.length);
    }
}
