package com.yaku.repository;

import com.yaku.db.ConexionDB;
import com.yaku.estructuras.ListaDobleHistorial;
import com.yaku.estructuras.ListaEnlazadaAsistencias;
import com.yaku.model.Horario;
import com.yaku.model.EstadoSuscripcion;
import com.yaku.model.Estudiante;
import com.yaku.model.Paquete;
import com.yaku.model.RegistroAsistencia;
import com.yaku.model.Suscripcion;
import com.yaku.service.AsistenciaService;
import com.yaku.service.HorarioService;
import com.yaku.service.ProgramaService;
import com.yaku.service.RecepcionService;
import com.yaku.estructuras.ArbolProgramas;
import com.yaku.service.CatalogoService;
import com.yaku.service.Comando;
import com.yaku.service.EstudianteService;
import com.yaku.service.GestorDeshacer;
import com.yaku.service.SuscripcionService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba de integracion: repositorios JDBC y servicios contra una base H2 EN
 * MEMORIA (jdbc:h2:mem:), creada con el mismo schema.sql de la aplicacion.
 * No toca la base real de ./data.
 */
@DisplayName("Integracion · Repositorios JDBC y servicios sobre H2 en memoria")
class RepositoriosH2IntegracionTest {

    private final IEstudianteRepository estudiantes = new EstudianteRepositorySQL();
    private final ISuscripcionRepository suscripciones = new SuscripcionRepositorySQL();
    private final IAsistenciaRepository asistencias = new AsistenciaRepositorySQL();
    private final IHorarioRepository horarios = new HorarioRepositorySQL();

    @BeforeAll
    static void usarBaseEnMemoria() {
        System.setProperty(ConexionDB.PROPIEDAD_URL, "jdbc:h2:mem:yaku_test;DB_CLOSE_DELAY=-1");
    }

    @BeforeEach
    void limpiar() throws Exception {
        try (Statement st = ConexionDB.getInstancia().getConexion().createStatement()) {
            st.execute("DELETE FROM paquetes");
            st.execute("DELETE FROM horarios");
            st.execute("DELETE FROM asistencias");
            st.execute("DELETE FROM suscripciones");
            st.execute("DELETE FROM estudiantes");
            st.execute("DELETE FROM programas WHERE id > 9");   // deja la estructura sembrada
        }
        estudiantes.guardar(new Estudiante("EST001", "Mateo", "Quispe", "900"));
        estudiantes.guardar(new Estudiante("EST002", "Valentina", "Rojas", "901"));
    }

    @Test
    @DisplayName("CRUD de estudiantes (JDBC) || guardar 2, actualizar EST002, buscar EST999, eliminar EST001 || datos persistidos, null, ultimo id EST002")
    void crudEstudiantes() throws Exception {
        assertTrue(ConexionDB.getInstancia().getConexion().getMetaData().getURL().startsWith("jdbc:h2:mem:"));
        assertEquals(2, estudiantes.listarTodos().size());
        estudiantes.actualizar(new Estudiante("EST002", "Valentina", "Rojas Paz", "999"));
        assertEquals("Rojas Paz", estudiantes.buscarPorId("EST002").getApellido());
        assertNull(estudiantes.buscarPorId("EST999"));
        assertEquals("EST002", estudiantes.obtenerUltimoId());
        estudiantes.eliminar("EST001");
        assertNull(estudiantes.buscarPorId("EST001"));
    }

    @Test
    @DisplayName("Suscripciones y asistencias (JDBC) || guardar suscripcion y 3 asistencias de EST001 || id generado, listarPorFecha por id, listarPorEstudiante por fecha/hora, contar = 3")
    void suscripcionesYAsistencias() {
        Suscripcion s = new Suscripcion(0, "EST001", 5, LocalDate.of(2026, 12, 1), EstadoSuscripcion.ACTIVA);
        suscripciones.guardar(s);
        assertTrue(s.getId() > 0);
        s.setClasesRestantes(4);
        suscripciones.actualizar(s);
        assertEquals(4, suscripciones.buscarPorEstudiante("EST001").getClasesRestantes());

        LocalDate hoy = LocalDate.of(2026, 12, 3);
        asistencias.guardar(new RegistroAsistencia(0, "EST001", hoy, LocalTime.of(10, 0)));
        asistencias.guardar(new RegistroAsistencia(0, "EST001", hoy, LocalTime.of(8, 0)));
        asistencias.guardar(new RegistroAsistencia(0, "EST001", hoy.minusDays(1), LocalTime.of(9, 0)));
        assertEquals(2, asistencias.listarPorFecha(hoy).size());
        assertEquals(LocalTime.of(10, 0), asistencias.listarPorFecha(hoy).get(0).getHora()); // por id
        assertEquals(hoy.minusDays(1), asistencias.listarPorEstudiante("EST001").get(0).getFecha());
        assertEquals(3, asistencias.contarPorEstudiante("EST001"));
        assertEquals(0, asistencias.contarPorEstudiante("EST002"));
    }

    @Test
    @DisplayName("Horarios y MatrizHorarios || 7 alumnos piden lunes 07:00 (cupo 6); quitar uno; horario de alumno inexistente || 6 guardados y el 7.o CELDA_LLENA; al liberar entra; FK lanza RepositorioException")
    void horariosConCupo() {
        for (int i = 3; i <= 8; i++) {
            estudiantes.guardar(new Estudiante(String.format("EST%03d", i), "N" + i, "A" + i, "9"));
        }
        HorarioService hs = new HorarioService(horarios);
        boolean[][] lunes7 = new boolean[6][4];
        lunes7[0][0] = true;
        for (int i = 1; i <= 6; i++) {
            assertEquals(HorarioService.Resultado.GUARDADO, hs.guardarHorario(String.format("EST%03d", i), lunes7).resultado());
        }
        HorarioService.Guardado lleno = hs.guardarHorario("EST007", lunes7);
        assertEquals(HorarioService.Resultado.CELDA_LLENA, lleno.resultado());
        assertEquals(0, lleno.dia());
        assertTrue(new HorarioService(horarios).matriz().estaLlena(0, 0));       // recalculada desde la BD
        assertEquals(HorarioService.Resultado.GUARDADO,                          // re-guardar el suyo no cuenta doble
                hs.guardarHorario("EST001", lunes7).resultado());

        hs.guardarHorario("EST002", new boolean[6][4]);                          // EST002 deja el turno
        assertEquals(5, hs.matriz().ocupados(0, 0));
        assertEquals(HorarioService.Resultado.GUARDADO, hs.guardarHorario("EST007", lunes7).resultado());
        assertEquals(1, horarios.contarPorEstudiante("EST007"));
        assertThrows(RepositorioException.class,
                () -> horarios.reemplazarDe("EST999", new Horario[]{new Horario("EST999", 1, 1)}));
    }

    @Test
    @DisplayName("Arbol de programas desde la BD || tabla vacia o sembrada; alumnos en Basico y Avanzado; agregar 'Master' bajo Avanzado; eliminar niveles || arbol de 9 nodos; filtro Formativo = subarbol; conteo postorden; Master persiste al reconstruir; no se elimina nivel con alumnos")
    void programasPersistidos() {
        ProgramaService ps = new ProgramaService(new ProgramaRepositorySQL(), estudiantes);
        ArbolProgramas a = ps.arbol();
        assertEquals(9, a.tamanio());
        int basico = a.buscar("Básico").getId();
        int avanzado = a.buscar("Avanzado").getId();
        estudiantes.actualizar(new Estudiante("EST001", "Mateo", "Quispe", "900", basico));
        estudiantes.actualizar(new Estudiante("EST002", "Valentina", "Rojas", "901", avanzado));
        assertEquals(basico, estudiantes.buscarPorId("EST001").getNivelId());

        Estudiante[] todos = estudiantes.listarTodos().toArray(new Estudiante[0]);
        Estudiante[] formativo = ps.filtrarPorPrograma(todos, a.buscar("Formativo").getId());
        assertEquals(1, formativo.length);
        assertEquals("EST001", formativo[0].getId());
        assertEquals(2, ps.filtrarPorPrograma(todos, a.getRaiz().getId()).length);

        ArbolProgramas.ConteoPrograma[] conteo = ps.conteoPorPrograma();
        assertEquals(2, conteo[conteo.length - 1].total());           // raiz al final (postorden)

        assertEquals(ProgramaService.Resultado.HECHO, ps.agregarSubnivel(avanzado, "Master", ArbolProgramas.Lado.IZQUIERDO));
        assertEquals(ProgramaService.Resultado.LADO_OCUPADO, ps.agregarSubnivel(avanzado, "Otro", ArbolProgramas.Lado.IZQUIERDO));
        assertEquals(ProgramaService.Resultado.NOMBRE_REPETIDO, ps.agregarSubnivel(avanzado, "básico", ArbolProgramas.Lado.DERECHO));
        ProgramaService recargado = new ProgramaService(new ProgramaRepositorySQL(), estudiantes);
        assertEquals("Master", recargado.arbol().buscarPorId(avanzado).getIzquierdo().getNombre());
        assertEquals(10, recargado.arbol().tamanio());

        assertEquals(ProgramaService.Resultado.TIENE_ALUMNOS, ps.eliminarNivel(basico));
        assertEquals(ProgramaService.Resultado.NO_ES_HOJA, ps.eliminarNivel(avanzado));
        assertEquals(ProgramaService.Resultado.ES_RAIZ, ps.eliminarNivel(a.getRaiz().getId()));
        int master = ps.arbol().buscar("Master").getId();
        assertEquals(ProgramaService.Resultado.HECHO, ps.eliminarNivel(master));
        assertEquals(9, new ProgramaService(new ProgramaRepositorySQL(), estudiantes).arbol().tamanio());
        assertThrows(RepositorioException.class,                        // FK estudiantes.nivel_id
                () -> estudiantes.actualizar(new Estudiante("EST001", "M", "Q", "9", 999)));
    }

    @Test
    @DisplayName("Historial del alumno (lista doble) || EST001 abona 5 y asiste 3 dias (1/12, 2/12 y hoy); navegar || 3 nodos en orden de fecha; cursor en la ultima; retroceder/avanzar/inicio; resumen 3 asistencias, 5 abonadas, saldo 2")
    void historialDelAlumno() {
        SuscripcionService ss = new SuscripcionService(suscripciones);
        AsistenciaService as = new AsistenciaService(asistencias, ss);
        ss.abonar("EST001", 5);
        asistencias.guardar(new RegistroAsistencia(0, "EST001", LocalDate.of(2026, 12, 2), LocalTime.of(9, 0)));
        asistencias.guardar(new RegistroAsistencia(0, "EST001", LocalDate.of(2026, 12, 1), LocalTime.of(18, 0)));
        ss.registrarUsoClase(ss.obtenerActiva("EST001"));
        ss.registrarUsoClase(ss.obtenerActiva("EST001"));
        as.registrar("EST001");

        ListaDobleHistorial h = as.historialDe("EST001");
        assertEquals(3, h.tamanio());
        assertEquals(LocalDate.of(2026, 12, 1), h.recorrerAdelante()[0].getFecha());
        assertEquals(LocalDate.now(), h.actual().getFecha());            // cursor en la cola
        assertFalse(h.tieneSiguiente());
        assertTrue(h.retroceder());
        assertEquals(LocalDate.of(2026, 12, 2), h.actual().getFecha());
        h.irAlInicio();
        assertFalse(h.retroceder());
        assertEquals(1, h.posicionActual());

        AsistenciaService.ResumenHistorial r = as.resumen(h);
        assertEquals(3, r.asistencias());
        assertEquals(5, r.clasesAbonadas());
        assertEquals(2, r.saldo());
        assertEquals(0, as.historialDe("EST002").tamanio());              // alumno sin asistencias
        assertNull(as.historialDe("EST002").actual());
    }

    private static String[] ids(Estudiante[] arr) {
        String[] r = new String[arr.length];
        for (int i = 0; i < arr.length; i++) {
            r[i] = arr[i].getId();
        }
        return r;
    }

    @Test
    @DisplayName("Padron del ABB (exportar/importar) || 7 alumnos; exportar en preorden, eliminar uno de la BD, importar en un servicio nuevo; luego exportar e importar en inorden || preorden y altura identicos, 1 alumno restaurado; el inorden degenera el ABB (altura 7)")
    void padronPreorden(@TempDir Path dir) throws Exception {
        SuscripcionService ss = new SuscripcionService(suscripciones);
        EstudianteService es = new EstudianteService(estudiantes, ss, asistencias, horarios);
        es.registrar("Lucía", "Mendoza", "1");
        es.registrar("Ana", "Abad", "2");
        es.registrar("Raúl", "Torres", "3");
        es.registrar("Pía", "Flores", "4");
        es.registrar("Iván", "Vargas", "5");
        String[] preorden = ids(es.indicePorNombre().preorden());
        int altura = es.indicePorNombre().altura();
        assertEquals(7, preorden.length);

        Path archivo = dir.resolve("padron.txt");
        assertEquals(7, es.exportarPadron(archivo, EstudianteService.Recorrido.PREORDEN));
        assertTrue(Files.readAllLines(archivo).get(2).startsWith(preorden[0] + "|"));   // la raiz primero
        assertEquals(EstudianteService.ResultadoEliminacion.ELIMINADO, es.eliminar("EST006"));   // Flores

        EstudianteService otro = new EstudianteService(estudiantes, ss, asistencias, horarios);   // indice por medianas
        EstudianteService.Importacion imp = otro.importarPadron(archivo);
        assertEquals(7, imp.leidos());
        assertEquals(1, imp.restaurados());
        assertNotNull(estudiantes.buscarPorId("EST006"));
        assertArrayEquals(preorden, ids(otro.indicePorNombre().preorden()));             // misma forma
        assertEquals(altura, otro.indicePorNombre().altura());

        Path alfabetico = dir.resolve("inorden.txt");
        otro.exportarPadron(alfabetico, EstudianteService.Recorrido.INORDEN);
        assertEquals(7, otro.importarPadron(alfabetico).alturaDespues());               // lista degenerada

        Files.writeString(dir.resolve("malo.txt"), "EST001|sin apellido\n");
        assertThrows(java.io.IOException.class, () -> otro.importarPadron(dir.resolve("malo.txt")));
    }

    @Test
    @DisplayName("Bug FK al eliminar estudiante || eliminar alumno con suscripcion CANCELADA / con asistencias / con horario / sin nada || TIENE_REGISTROS_ASOCIADOS x3 (sin excepcion) y ELIMINADO")
    void eliminarBloqueaPorRegistros() {
        SuscripcionService ss = new SuscripcionService(suscripciones);
        EstudianteService es = new EstudianteService(estudiantes, ss, asistencias, horarios);

        ss.abonar("EST001", 2);
        ss.cancelar("EST001");
        assertEquals(EstudianteService.ResultadoEliminacion.TIENE_REGISTROS_ASOCIADOS, es.eliminar("EST001"));
        assertTrue(es.resumenRegistrosAsociados("EST001").contains("CANCELADA"));

        Estudiante e3 = es.registrar("Diego", "Fernández", "902");
        asistencias.guardar(new RegistroAsistencia(0, e3.getId(), LocalDate.now(), LocalTime.of(9, 0)));
        assertEquals(EstudianteService.ResultadoEliminacion.TIENE_REGISTROS_ASOCIADOS, es.eliminar(e3.getId()));

        Estudiante e4 = es.registrar("Camila", "Torres", "903");
        horarios.reemplazarDe(e4.getId(), new Horario[]{new Horario(e4.getId(), 2, 3)});
        assertEquals(EstudianteService.ResultadoEliminacion.TIENE_REGISTROS_ASOCIADOS, es.eliminar(e4.getId()));

        assertEquals(EstudianteService.ResultadoEliminacion.ELIMINADO, es.eliminar("EST002"));
        assertEquals(EstudianteService.ResultadoEliminacion.NO_EXISTE, es.eliminar("EST002"));
    }

    @Test
    @DisplayName("Deshacer con PilaAcciones || eliminar EST002 y deshacer; registrar EST003 con suscripcion y deshacer || EST002 restaurado; el 2.o deshacer falla y la accion sigue en la pila")
    void deshacer() {
        SuscripcionService ss = new SuscripcionService(suscripciones);
        EstudianteService es = new EstudianteService(estudiantes, ss, asistencias, horarios);
        GestorDeshacer gestor = new GestorDeshacer();

        Estudiante e2 = es.buscarPorId("EST002");
        assertEquals(EstudianteService.ResultadoEliminacion.ELIMINADO, es.eliminar("EST002"));
        gestor.registrar(new Comando("Eliminacion de EST002", () -> es.restaurar(e2)));
        gestor.deshacer();
        assertNotNull(es.buscarPorId("EST002"));
        assertEquals(2, es.listarTodos().length);

        Estudiante nuevo = es.registrar("Luciana", "Castro", "904");
        gestor.registrar(new Comando("Registro de " + nuevo.getId(), () -> es.descartar(nuevo)));
        ss.abonar(nuevo.getId(), 12);
        assertThrows(IllegalStateException.class, gestor::deshacer);
        assertEquals(1, gestor.cantidad());                  // no se perdio la accion
        assertNotNull(es.buscarPorId(nuevo.getId()));
    }

    @Test
    @DisplayName("Catalogo de paquetes persistido (arreglo) || tabla vacia; agregar 'Verano 16'; eliminar pos. 0; llenar hasta 10; deshacer || 3 estandar al iniciar; se recarga igual desde la BD; desplazamiento; CATALOGO_LLENO; copia restaurada")
    void catalogoPersistido() {
        IPaqueteRepository paquetes = new PaqueteRepositorySQL();
        CatalogoService cs = new CatalogoService(paquetes);
        assertEquals(3, cs.catalogo().tamanio());                    // se siembra el catalogo estandar
        assertEquals(3, paquetes.listarTodos().size());

        CatalogoService.Cambio alta = cs.agregar(new Paquete("Verano 16", 16, 144.0));
        assertEquals(CatalogoService.Resultado.HECHO, alta.resultado());
        assertEquals(CatalogoService.Resultado.NOMBRE_REPETIDO, cs.agregar(new Paquete("verano 16", 8, 1)).resultado());
        CatalogoService recargado = new CatalogoService(paquetes);  // BD -> arreglo
        assertEquals(3, recargado.catalogo().buscarPorNombre("Verano 16"));

        cs.eliminar(0);
        assertEquals("Estandar 24", cs.catalogo().obtener(0).nombre());   // desplazamiento
        assertEquals(3, cs.catalogo().tamanio());
        for (int i = 0; i < 7; i++) {
            cs.agregar(new Paquete("Extra " + i, 10 + i, 100));
        }
        assertTrue(cs.catalogo().estaLleno());
        assertEquals(CatalogoService.Resultado.CATALOGO_LLENO, cs.agregar(new Paquete("Otro", 5, 50)).resultado());

        cs.restaurar(alta.anterior());                                  // deshacer: copia previa al alta
        assertEquals(3, cs.catalogo().tamanio());
        assertEquals(-1, new CatalogoService(paquetes).catalogo().buscarPorNombre("Verano 16"));
    }

    @Test
    @DisplayName("Asistencias del dia en lista enlazada || registrar EST001 y EST002, ordenar por id, buscar EST002, anular la de EST001 (quedo AGOTADA) y deshacer || lista con 2, 1 tras anular; clase devuelta y ACTIVA; al deshacer vuelve el registro y se descuenta otra vez")
    void asistenciasDelDia() {
        SuscripcionService ss = new SuscripcionService(suscripciones);
        AsistenciaService as = new AsistenciaService(asistencias, ss);
        ss.abonar("EST001", 1);
        ss.abonar("EST002", 5);
        AsistenciaService.Registro r1 = as.registrar("EST001");
        as.registrar("EST002");
        assertTrue(r1.agotada());
        assertEquals(2, as.asistenciasDeHoy().obtenerTamanio());
        as.ordenarDelDia(AsistenciaService.Orden.ID, null);
        assertEquals(r1.asistencia().getId(), as.asistenciasDeHoy().recorrer()[0].getId());
        assertEquals(1, as.buscarHoyPorAlumno("EST002").length);

        AsistenciaService.Anulacion an = as.anular(r1.asistencia().getId());
        assertTrue(an.claseDevuelta());
        assertEquals(1, as.asistenciasDeHoy().obtenerTamanio());
        assertEquals(0, asistencias.contarPorEstudiante("EST001"));
        assertSame(EstadoSuscripcion.ACTIVA, ss.obtenerSuscripcion("EST001").getEstado());
        assertEquals(1, ss.obtenerSuscripcion("EST001").getClasesRestantes());
        assertNull(as.anular(99999).registro());

        as.deshacerAnulacion(an);
        assertEquals(2, as.asistenciasDeHoy().obtenerTamanio());
        assertEquals(1, asistencias.contarPorEstudiante("EST001"));
        assertSame(EstadoSuscripcion.AGOTADA, ss.obtenerSuscripcion("EST001").getEstado());
        assertEquals(2, new AsistenciaService(asistencias, ss).asistenciasDeHoy().obtenerTamanio());   // desde la BD
    }

    @Test
    @DisplayName("Indice de saldos AVL por codigo || 5 alumnos con saldo cargados en orden ascendente, descendente y por fecha || consultas sin ir a la BD; 2 rotaciones en asc y en desc; |FE|<=1 en todos los ordenes")
    void indiceDeSaldosAvl() {
        for (int i = 3; i <= 5; i++) {
            estudiantes.guardar(new Estudiante(String.format("EST%03d", i), "N" + i, "A" + i, "9"));
        }
        for (int i = 1; i <= 5; i++) {
            suscripciones.guardar(new Suscripcion(0, String.format("EST%03d", i), i,
                    LocalDate.of(2026, 1, 6 - i), EstadoSuscripcion.ACTIVA));
        }
        SuscripcionService ss = new SuscripcionService(suscripciones);
        assertEquals(5, ss.indiceSaldos().tamanio());
        assertEquals(3, ss.indiceSaldos().altura());
        assertTrue(ss.indiceSaldos().estaBalanceado());
        assertEquals(2, ss.indiceSaldos().logRotaciones().length);           // carga inicial ascendente
        assertEquals(4, ss.obtenerActiva("EST004").getClasesRestantes());
        assertNull(ss.obtenerSuscripcion("EST099"));

        assertEquals(2, ss.reconstruirIndice(ISuscripcionRepository.Orden.CODIGO_DESCENDENTE));
        assertTrue(ss.indiceSaldos().logRotaciones()[0].startsWith("Rotación simple derecha"));
        ss.reconstruirIndice(ISuscripcionRepository.Orden.FECHA_INICIO);   // fechas en orden inverso al codigo
        assertTrue(ss.indiceSaldos().estaBalanceado());
        assertArrayEquals(new String[]{"EST001", "EST002", "EST003", "EST004", "EST005"},
                ss.indiceSaldos().inorden());
    }

    @Test
    @DisplayName("Deshacer abonos con la pila || abono que crea la suscripcion; recarga de una AGOTADA; abono ya usado || se elimina la suscripcion; vuelve a AGOTADA con 0; IllegalStateException y la accion queda en la pila")
    void deshacerAbonos() {
        SuscripcionService ss = new SuscripcionService(suscripciones);
        AsistenciaService as = new AsistenciaService(asistencias, ss);
        GestorDeshacer gestor = new GestorDeshacer();

        SuscripcionService.Abono nuevo = ss.registrarAbono("EST001", 12);
        gestor.registrar(new Comando("Abono EST001", () -> ss.deshacerAbono(nuevo)));
        assertEquals("Abono EST001", gestor.descripcionPendiente());   // peek
        gestor.deshacer();
        assertNull(ss.obtenerSuscripcion("EST001"));
        assertNull(suscripciones.buscarPorEstudiante("EST001"));

        ss.abonar("EST002", 1);
        as.registrar("EST002");                                       // queda AGOTADA
        SuscripcionService.Abono recarga = ss.registrarAbono("EST002", 5);
        ss.deshacerAbono(recarga);
        assertSame(EstadoSuscripcion.AGOTADA, ss.obtenerSuscripcion("EST002").getEstado());
        assertEquals(0, suscripciones.buscarPorEstudiante("EST002").getClasesRestantes());

        SuscripcionService.Abono usado = ss.registrarAbono("EST002", 1);
        gestor.registrar(new Comando("Abono EST002", () -> ss.deshacerAbono(usado)));
        as.registrar("EST002");
        assertThrows(IllegalStateException.class, gestor::deshacer);
        assertEquals(1, gestor.cantidad());
    }

    @Test
    @DisplayName("Servicios con estructuras (AVL, colas, listas) || abonar, cancelar, fila de recepcion: llegadas, duplicado, frente, atender x3 (el ultimo sin saldo) || orden FIFO, YA_EN_FILA, clase descontada, sin saldo sale igual; lista del dia con 2 e historial con 1")
    void serviciosConEstructuras() {
        SuscripcionService ss = new SuscripcionService(suscripciones);
        AsistenciaService as = new AsistenciaService(asistencias, ss);

        Suscripcion s = ss.abonar("EST001", 3);
        assertSame(EstadoSuscripcion.ACTIVA, ss.obtenerSuscripcion("EST001").getEstado());   // AVL
        ss.abonar("EST002", 1);
        assertEquals(1, ss.renovacionesPendientes().frente().getClasesRestantes());

        RecepcionService rs = new RecepcionService(as, new HorarioService(horarios));
        assertTrue(rs.estaVacia());
        assertNull(rs.siguiente());
        assertNull(rs.atenderSiguiente());                                   // fila vacia
        assertEquals(RecepcionService.ResultadoLlegada.EN_FILA, rs.llega("EST002"));
        assertEquals(RecepcionService.ResultadoLlegada.EN_FILA, rs.llega("EST001"));
        assertEquals(RecepcionService.ResultadoLlegada.YA_EN_FILA, rs.llega("EST002"));
        assertEquals("EST002", rs.siguiente().estudianteId());               // frente (peek)
        assertEquals(2, rs.filaEnOrden().length);

        RecepcionService.Atencion primero = rs.atenderSiguiente();          // EST002: saldo 1 -> 0
        assertEquals("EST002", primero.llegada().estudianteId());
        assertTrue(primero.registro().agotada());
        RecepcionService.Atencion at = rs.atenderSiguiente();
        assertEquals("EST001", at.llegada().estudianteId());
        assertEquals(AsistenciaService.Resultado.REGISTRADA, at.registro().resultado());
        assertEquals(2, ss.obtenerSuscripcion("EST001").getClasesRestantes());
        rs.llega("EST002");                                                  // sin saldo: sale igual
        assertEquals(AsistenciaService.Resultado.SIN_SUSCRIPCION_ACTIVA, rs.atenderSiguiente().registro().resultado());
        assertTrue(rs.estaVacia());

        ListaEnlazadaAsistencias delDia = as.asistenciasDeHoy();
        assertEquals(2, delDia.obtenerTamanio());
        ListaDobleHistorial h = as.historialDe("EST001");
        assertEquals(1, h.tamanio());

        ss.abonar("EST002", 1);
        ss.cancelar("EST002");
        assertSame(EstadoSuscripcion.CANCELADA, ss.obtenerSuscripcion("EST002").getEstado());
        assertEquals(EstadoSuscripcion.CANCELADA, ss.listarTodas()[1].getEstado());
        assertSame(ss.obtenerSuscripcion("EST001"), ss.listarTodas()[0]);   // inorden por codigo

    }
}
