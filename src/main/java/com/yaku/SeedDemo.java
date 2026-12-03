package com.yaku;

import com.yaku.db.ConexionDB;
import com.yaku.repository.EstudianteRepositorySQL;
import com.yaku.repository.PaqueteRepositorySQL;
import com.yaku.repository.ProgramaRepositorySQL;
import com.yaku.service.CatalogoService;
import com.yaku.service.HorarioService;
import com.yaku.service.ProgramaService;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Carga datos de demostracion en la base H2 local (./data/yaku) para que cada
 * pantalla y cada estructura se vea poblada:
 * <ul>
 *   <li>ArbolProgramas: la estructura de Yaku (la siembra ProgramaService) y
 *       20 alumnos repartidos en sus niveles.</li>
 *   <li>ABB de estudiantes: 20 alumnos (el servicio los carga al iniciar).</li>
 *   <li>ArbolAVLSuscripciones: 18 suscripciones con codigos correlativos.</li>
 *   <li>ColaPrioridadRenovaciones: saldos 0..3 (AGOTADAS y ACTIVAS).</li>
 *   <li>ListaEnlazadaAsistencias: asistencias de hoy en desorden de hora.</li>
 *   <li>ListaDobleHistorial: varias semanas de asistencias por alumno. El
 *       saldo de cada suscripcion es coherente: clases abonadas = saldo +
 *       asistencias.</li>
 *   <li>MatrizHorarios: turnos semanales; el turno 18:00 de HOY queda lleno
 *       (6 de 6 cupos).</li>
 *   <li>CatalogoPaquetes: el catalogo estandar (lo siembra CatalogoService).</li>
 * </ul>
 *
 * OJO: primero BORRA todos los datos para dejar un estado limpio y
 * predecible. Ejecutar con:
 *
 *   mvn -q compile exec:java@seed
 */
public class SeedDemo {

    // id, nombre, apellido, telefono, nivel (nombre del nodo del arbol de programas)
    private static final String[][] ALUMNOS = {
            {"EST001", "Mateo",      "Quispe",    "+51 987 654 321", "Básico"},
            {"EST002", "Valentina",  "Rojas",     "+51 954 118 902", "Intermedio"},
            {"EST003", "Diego",      "Fernández", "+51 921 447 655", "Perfeccionamiento"},
            {"EST004", "Camila",     "Torres",    "+51 998 210 774", "Básico"},
            {"EST005", "Sebastián",  "Vargas",    "+51 936 552 108", "Aprendizaje"},
            {"EST006", "Luciana",    "Castro",    "+51 942 883 019", "Intermedio"},
            {"EST007", "Thiago",     "Mendoza",   "+51 915 706 244", "Avanzado"},
            {"EST008", "Isabella",   "Ríos",      "+51 967 330 581", "Básico"},
            {"EST009", "Adriano",    "Salazar",   "+51 903 619 470", "Perfeccionamiento"},
            {"EST010", "Antonella",  "Chávez",    "+51 989 002 156", "Aprendizaje"},
            {"EST011", "Joaquín",    "Paredes",   "+51 912 334 870", "Intermedio"},
            {"EST012", "Renata",     "Huamán",    "+51 951 220 413", "Básico"},
            {"EST013", "Gael",       "Flores",    "+51 973 118 650", "Avanzado"},
            {"EST014", "Micaela",    "Gutiérrez", "+51 934 776 091", "Aprendizaje"},
            {"EST015", "Bruno",      "Ramírez",   "+51 908 451 327", "Perfeccionamiento"},
            {"EST016", "Ariana",     "Cáceres",   "+51 962 509 884", "Intermedio"},
            {"EST017", "Leonardo",   "Espinoza",  "+51 927 063 512", "Avanzado"},
            {"EST018", "Daniela",    "Aguilar",   "+51 945 812 236", "Básico"},
            {"EST019", "Samuel",     "Navarro",   "+51 981 390 745", "Aprendizaje"},
            {"EST020", "Fernanda",   "León",      "+51 916 274 058", null},
    };

    // estudiante_id, clases_restantes, estado, fecha_inicio. Los codigos van
    // en orden ascendente: el AVL los recibe como el caso que mas rota.
    private static final Object[][] SUSCRIPCIONES = {
            {"EST001",  8, "ACTIVA",    "2026-10-14"},
            {"EST002",  2, "ACTIVA",    "2026-10-02"},
            {"EST003", 20, "ACTIVA",    "2026-09-20"},
            {"EST004",  0, "AGOTADA",   "2026-09-11"},
            {"EST005",  3, "ACTIVA",    "2026-10-18"},
            {"EST006", 15, "ACTIVA",    "2026-10-30"},
            {"EST007",  4, "CANCELADA", "2026-08-08"},
            {"EST008",  1, "ACTIVA",    "2026-10-25"},
            {"EST009", 11, "ACTIVA",    "2026-10-05"},
            {"EST011",  6, "ACTIVA",    "2026-11-02"},
            {"EST012",  0, "AGOTADA",   "2026-09-29"},
            {"EST013", 18, "ACTIVA",    "2026-11-10"},
            {"EST014",  3, "ACTIVA",    "2026-10-21"},
            {"EST015",  9, "ACTIVA",    "2026-10-12"},
            {"EST016",  1, "ACTIVA",    "2026-11-01"},
            {"EST017", 22, "ACTIVA",    "2026-11-15"},
            {"EST018",  5, "ACTIVA",    "2026-10-27"},
            {"EST019",  2, "ACTIVA",    "2026-11-06"},
            // EST010 (Antonella) y EST020 (Fernanda) quedan SIN suscripcion.
    };

    // Asistencias de dias anteriores por alumno: {estudiante_id, cantidad, hora}.
    // Se reparten cada 2-3 dias hacia atras desde ayer.
    private static final Object[][] HISTORIAL = {
            {"EST001", 4, "09:00"}, {"EST002", 10, "17:00"}, {"EST003", 3, "08:10"},
            {"EST004", 12, "16:00"}, {"EST005", 9, "18:30"}, {"EST006", 4, "11:40"},
            {"EST007", 8, "07:30"}, {"EST008", 11, "19:00"}, {"EST009", 12, "10:25"},
            {"EST011", 6, "18:05"}, {"EST012", 12, "16:10"}, {"EST013", 6, "07:05"},
            {"EST014", 9, "09:15"}, {"EST015", 15, "16:20"}, {"EST016", 11, "18:10"},
            {"EST017", 2, "07:10"}, {"EST018", 7, "09:30"}, {"EST019", 10, "18:20"},
    };

    // Asistencias de hoy {estudiante_id, hora}, en desorden de hora a proposito.
    private static final String[][] ASISTENCIAS_HOY = {
            {"EST009", "10:30"}, {"EST003", "08:15"}, {"EST006", "11:45"},
            {"EST001", "09:02"}, {"EST013", "07:12"},
    };

    public static void main(String[] args) throws Exception {
        Connection conn = ConexionDB.getInstancia().getConexion();  // crea el esquema si no existe

        try (Statement st = conn.createStatement()) {
            st.execute("DELETE FROM horarios");
            st.execute("DELETE FROM asistencias");
            st.execute("DELETE FROM suscripciones");
            st.execute("DELETE FROM estudiantes");
            st.execute("UPDATE programas SET padre_id = NULL");
            st.execute("DELETE FROM programas");
            st.execute("ALTER TABLE programas ALTER COLUMN id RESTART WITH 1");
            st.execute("DELETE FROM paquetes");
            st.execute("ALTER TABLE paquetes ALTER COLUMN id RESTART WITH 1");
        }
        // Los servicios siembran la estructura de programas y el catalogo estandar.
        ProgramaService programas = new ProgramaService(new ProgramaRepositorySQL(), new EstudianteRepositorySQL());
        CatalogoService catalogo = new CatalogoService(new PaqueteRepositorySQL());

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO estudiantes (id, nombre, apellido, telefono, nivel_id) VALUES (?, ?, ?, ?, ?)")) {
            for (String[] a : ALUMNOS) {
                ps.setString(1, a[0]);
                ps.setString(2, a[1]);
                ps.setString(3, a[2]);
                ps.setString(4, a[3]);
                if (a[4] == null) {
                    ps.setNull(5, Types.INTEGER);
                } else {
                    ps.setInt(5, programas.arbol().buscar(a[4]).getId());
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO suscripciones (estudiante_id, clases_restantes, fecha_inicio, estado) VALUES (?, ?, ?, ?)")) {
            for (Object[] s : SUSCRIPCIONES) {
                ps.setString(1, (String) s[0]);
                ps.setInt(2, (Integer) s[1]);
                ps.setDate(3, Date.valueOf(LocalDate.parse((String) s[3])));
                ps.setString(4, (String) s[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }

        int pasadas = 0;
        LocalDate hoy = LocalDate.now();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO asistencias (estudiante_id, fecha, hora) VALUES (?, ?, ?)")) {
            for (int i = 0; i < HISTORIAL.length; i++) {
                Object[] h = HISTORIAL[i];
                int paso = 2 + i % 2;   // cada 2 o 3 dias
                LocalTime hora = LocalTime.parse((String) h[2]);
                for (int k = (Integer) h[1]; k >= 1; k--) {
                    ps.setString(1, (String) h[0]);
                    ps.setDate(2, Date.valueOf(hoy.minusDays((long) k * paso)));
                    ps.setTime(3, Time.valueOf(hora.plusMinutes((k * 7L) % 11)));
                    ps.addBatch();
                    pasadas++;
                }
            }
            for (String[] a : ASISTENCIAS_HOY) {
                ps.setString(1, a[0]);
                ps.setDate(2, Date.valueOf(hoy));
                ps.setTime(3, Time.valueOf(LocalTime.parse(a[1])));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        int turnos = sembrarHorarios(conn, hoy);
        new HorarioService(new com.yaku.repository.HorarioRepositorySQL());   // valida que la matriz recalcula

        System.out.printf(
                "Datos de demostracion cargados: %d alumnos, %d programas, %d paquetes, %d suscripciones, "
                        + "%d asistencias de hoy, %d asistencias anteriores y %d turnos de horario.%n",
                ALUMNOS.length, programas.arbol().tamanio(), catalogo.catalogo().tamanio(), SUSCRIPCIONES.length,
                ASISTENCIAS_HOY.length, pasadas, turnos);
    }

    /**
     * Horarios: cada alumno con suscripcion ACTIVA tiene 2 turnos semanales
     * (dias alternos). Ademas el turno 18:00-19:00 de HOY (o del lunes si hoy
     * es domingo) se llena con 6 alumnos para mostrar una celda llena.
     */
    private static int sembrarHorarios(Connection conn, LocalDate hoy) throws Exception {
        int diaHoy = Math.max(0, HorarioService.indiceDia(hoy));
        int n = 0;
        try (PreparedStatement ps = conn.prepareStatement(
                "MERGE INTO horarios (estudiante_id, dia, turno) KEY (estudiante_id, dia, turno) VALUES (?, ?, ?)")) {
            String[] lleno = {"EST002", "EST005", "EST011", "EST016", "EST019", "EST008"};
            for (String id : lleno) {
                ps.setString(1, id);
                ps.setInt(2, diaHoy);
                ps.setInt(3, 3);
                ps.addBatch();
                n++;
            }
            for (int i = 0; i < SUSCRIPCIONES.length; i++) {
                Object[] s = SUSCRIPCIONES[i];
                if (!"ACTIVA".equals(s[2])) {
                    continue;
                }
                int turno = i % 3;               // 07:00, 09:00 o 16:00
                int dia1 = i % 6;
                int dia2 = (i + 2) % 6;
                for (int dia : new int[]{dia1, dia2}) {
                    ps.setString(1, (String) s[0]);
                    ps.setInt(2, dia);
                    ps.setInt(3, turno);
                    ps.addBatch();
                    n++;
                }
            }
            ps.executeBatch();
        }
        return n;
    }
}
