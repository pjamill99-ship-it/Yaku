# Yaku — Documento de soporte para el informe

Sistema de gestión de una academia de natación (Java 17, JavaFX 24, H2 embebida, Maven).
Este documento reúne el material de los capítulos 11 (estructuras de datos) y 13 (pruebas),
la complejidad de cada operación y los diagramas del sistema.

**Principio de integración.** Ninguna estructura existe para mostrarse a sí misma: cada una es el
mecanismo con el que un servicio resuelve una función del negocio, y su visualización (recorridos,
factores de equilibrio, rotaciones) aparece dentro de la pantalla de negocio que la usa. Por eso
se eliminó la antigua pestaña «Estructuras» (era una demostración independiente, que el curso no
cuenta como integración).

## 1. Arquitectura: Base de datos → Objetos → Estructuras → Algoritmos → Interfaz

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Base de datos | `schema.sql`, `com.yaku.db` | Tablas `estudiantes`, `suscripciones`, `asistencias`, `horarios`, `paquetes` y `programas` en H2 (`./data/yaku`). |
| Objetos | `com.yaku.model`, `com.yaku.repository` | Los repositorios JDBC convierten cada fila en un objeto (`Estudiante`, `Suscripcion`, `RegistroAsistencia`, `Horario`, `Paquete`, `Programa`). Es el único lugar donde se usa `java.util.List`, solo para transportar los resultados. |
| Estructuras de datos | `com.yaku.estructuras` | Implementación propia con nodos y arreglos; **no usa `java.util`** (solo las interfaces funcionales de `java.util.function` para pasar fábricas de arreglos y criterios). |
| Algoritmos | `com.yaku.service` | Los servicios cargan los objetos en las estructuras al iniciar o en cada consulta, y aplican sobre ellas búsquedas, ordenamientos, recorridos y validaciones. Sin `stream()`, `List.sort` ni `Comparator`. |
| Interfaz gráfica | `com.yaku.ui` | JavaFX. Las vistas consumen las estructuras (arreglos y recorridos) y solo usan `FXCollections` para llenar los controles. |

Flujo típico: `SuscripcionService` lee las filas de `suscripciones` (`SuscripcionRepositorySQL`) → crea los
objetos `Suscripcion` → los inserta en el `ArbolAVLSuscripciones` con el código del alumno como clave →
cada consulta de saldo (recepción, Estudiantes, diálogo de abono) busca en el AVL en O(log n) → la pantalla
muestra el resultado.

## 2. Capítulo 11 — Estructuras de datos utilizadas

| Estructura | Información gestionada | Funcionalidad | Pantalla | Justificación |
|---|---|---|---|---|
| Arreglo unidimensional `Paquete[10]` + contador (`CatalogoPaquetes`) | Paquetes de clases (nombre, clases, precio), tabla `paquetes` | `CatalogoService`: agregar (rechaza con el catálogo lleno), editar, eliminar con desplazamiento, ordenar por S/ por clase, importar promociones (fusión sin nombres repetidos); copia manual antes de cada cambio para deshacer. El diálogo de abono arma sus opciones recorriendo el arreglo, resalta el mejor precio por clase y busca por cantidad de clases. | Suscripciones → «Catálogo de paquetes»; diálogo «Abonar clases» | El catálogo es pequeño y de tamaño acotado: el índice da acceso O(1), y los límites (capacidad 10) son una regla del negocio que el arreglo hace explícita. |
| Arreglo bidimensional `int[6][4]` (`MatrizHorarios`) | Cupos ocupados por día (lunes–sábado) y turno (4), máximo 6 por celda; tabla `horarios` | `HorarioService` recalcula la matriz desde la BD; valida el cupo antes de guardar el horario de un alumno; fila del día de hoy (recorrido por fila); turno más lleno de la semana (recorrido por columnas); turno de hoy del alumno. | Estudiantes → acción «Horario» (grilla 6×4); Inicio → «Ocupación de hoy»; Asistencias → columna «Turno hoy» | El horario semanal es una tabla de dimensiones fijas: la celda `[día][turno]` se consulta en O(1) y los reportes son recorridos de filas o columnas. |
| TAD (interfaz `TAD_GestionAsistencia`) | Operaciones sobre registros de asistencia | Contrato de la colección de asistencias del día que usa `AsistenciaService`. | (Asistencias, Inicio) | Separa el *qué* del *cómo*: la lista podría sustituirse sin cambiar el código cliente. |
| Lista enlazada simple (`ListaEnlazadaAsistencias`) | Asistencias del día | `AsistenciaService` la carga de la BD y la actualiza en cada registro; «Ordenar por» hora / alumno / n.º de registro con ordenamiento por inserción que reenlaza nodos; búsqueda por código de alumno; anular asistencia (borra de la BD, devuelve la clase y apila la acción inversa). | Asistencias → «Registradas hoy»; Inicio → «Asistencias de hoy» | El número de asistencias varía durante el día; insertar al final es O(1) con puntero a la cola, y eliminar/reordenar solo reenlaza nodos. |
| Lista doblemente enlazada con cursor (`ListaDobleHistorial`) | Historial completo de asistencias de un alumno | Diálogo «Historial»: tarjeta de la asistencia actual (fecha, hora, clase k de N), botones Primera, ◀ Anterior, Siguiente ▶, Última; resumen de asistencias, clases abonadas y saldo. | Estudiantes → acción «Historial» | El historial se navega en ambos sentidos desde cualquier punto: con el enlace `anterior`, retroceder es O(1) (en una lista simple sería O(n)). |
| Pila LIFO (`Pila` / `PilaAcciones`) | Acciones reversibles: registro, edición y eliminación de alumnos, abono de clases, cambios del catálogo y anulación de asistencias | `GestorDeshacer`: deshacer la última acción (`peek` → revertir → `pop`; si la reversión es imposible la acción queda en la pila); «Próxima a deshacer» (`peek`); contenido de la pila (`visualizar`). | Historial; botón «Deshacer» de la barra lateral | Deshacer siempre revierte lo más reciente: es exactamente la política LIFO, con push/pop/peek en O(1). |
| Cola FIFO (`ColaRecepcion`) | Alumnos que llegan a la piscina | `RecepcionService`: «Llegó» (enqueue, rechaza al alumno que ya está buscando en la cola), «Atender siguiente» (dequeue + registro de asistencia; sin saldo sale igual y se ofrece abonar), «Siguiente en fila» (frente). Toda asistencia entra por la fila. | Asistencias → «Fila de recepción» | Se atiende por orden de llegada; encolar y desencolar son O(1). También es la cola del BFS del grafo. |
| Cola de prioridad — montículo de mínimos sobre arreglo (`ColaPrioridadRenovaciones`) | Suscripciones no canceladas con saldo ≤ 3 | `SuscripcionService.renovacionesPendientes()`: sale primero la de menos clases; con empate, AGOTADA antes que ACTIVA. «Atender» desencola y abre el diálogo de abono. | Inicio → «Renovaciones pendientes» | La urgencia (saldo) define el orden de atención; el heap inserta y extrae en O(log n). |
| Árbol binario (`ArbolProgramas`, `NodoPrograma`) | Programas y niveles de la academia (tabla `programas`); nivel de cada alumno (`estudiantes.nivel_id`) | `ProgramaService` construye el árbol desde la BD; filtrar alumnos de un programa y de todo su subárbol; «Reporte de estructura académica» (preorden indentado); «Conteo de alumnos por programa» (postorden); combo de niveles (inorden); agregar subnivel en un lado libre; eliminar un nivel hoja sin alumnos. | Estudiantes → panel «Programas»; diálogo de registro/edición (combo «Nivel») | La oferta académica es jerárquica con a lo sumo dos ramas por programa; un alumno de un nivel pertenece a todos sus ancestros, que es justamente un subárbol. |
| Árbol binario de búsqueda (`ArbolBinarioBusqueda`) | Índice de estudiantes por «apellido nombre código» | `EstudianteService`: listado alfabético (inorden), búsqueda en vivo por prefijo, «Exportar padrón» (preorden, inorden o postorden) e «Importar padrón» (reconstruye el índice insertando en el orden del archivo: el preorden devuelve el mismo árbol). | Estudiantes (tabla, buscador, padrón); Asistencias → buscador de la recepción; Suscripciones (orden de la tabla) | Mantiene a los alumnos ordenados ante altas, bajas y ediciones sin reordenar; la búsqueda por prefijo poda ramas. Se carga insertando medianas para no degenerar. |
| Árbol AVL (`ArbolAVLSuscripciones`) | Suscripciones indexadas por código de alumno | `SuscripcionService`: `obtenerSuscripcion`/`obtenerActiva` consultan el AVL; se actualiza al crear, abonar, cancelar y consumir clases. «Índice de saldos (AVL)»: dibujo con FE por nodo, registro de rotaciones, consulta de saldo por código y «Reconstruir índice» en orden de código ascendente, descendente o por fecha de inicio. | Suscripciones → «Índice de saldos (AVL)»; consultas de saldo en Asistencias, Estudiantes, Inicio y el diálogo de abono | Los códigos son correlativos (EST001, EST002…) y llegan en orden ascendente: un ABB común degeneraría en lista; el AVL se rebalancea con rotaciones y garantiza O(log n). |
| Grafo dirigido con listas de adyacencia (`GrafoDirigido`) | Estados de una suscripción y transiciones permitidas | `MaquinaEstadosSuscripcion` valida cada cambio de estado; `SuscripcionService.puedeCancelarse` consulta la arista; BFS de estados alcanzables. | Suscripciones → botón «Cancelar» (habilitado según el grafo) | Las transiciones forman un grafo dirigido (CANCELADA → ACTIVA sí, CANCELADA → AGOTADA no); consultar una arista es directo. |

## 3. Complejidad (Big-O) de las operaciones

n = cantidad de elementos de la estructura; h = altura del árbol; V/E = vértices/aristas.

| Estructura | Operación | Complejidad |
|---|---|---|
| CatalogoPaquetes | `insertar`, `actualizar`, `obtener` | O(1) |
| | `eliminar` (desplazamiento) | O(n) |
| | `buscarPorClases`, `buscarPorNombre`, `recorrer`, `copiar`, `indiceMejorPrecio` | O(n) |
| | `ordenarPorPrecioPorClase` (inserción) | O(n²) peor caso, O(n) si ya está ordenado |
| | `fusionar` (n + m elementos, sin duplicados) | O(n·m) |
| MatrizHorarios (F = 6 días, C = 4 turnos) | `ocupar`, `liberar`, `ocupados`, `libres`, `estaLlena` | O(1) |
| | `filaDelDia` | O(C) |
| | `ocupacionPorDia`, `ocupacionPorTurno`, `turnoMasLleno`, `totalOcupados`, `limpiar` | O(F·C) |
| ListaEnlazadaAsistencias | `insertar` (al final, con puntero a la cola) | O(1) |
| | `eliminarPorId`, `buscarPorId`, `buscarPorEstudiante`, `recorrer` | O(n) |
| | `ordenarPorId`, `ordenarPorHora`, `ordenarPorAlumno` (inserción sobre nodos) | O(n²), memoria extra O(1) (la clave del alumno se calcula una vez por nodo) |
| ListaDobleHistorial | `insertarAlFinal`, `actual`, `avanzar`, `retroceder`, `irAlInicio`, `irAlFinal` | O(1) |
| | `recorrerAdelante`, `recorrerAtras` | O(n) |
| PilaAcciones / Pila | `push`, `pop`, `peek`, `estaVacia`, `tamanio` | O(1) |
| | `visualizar`, `aLista` | O(n) |
| ColaRecepcion | `enqueue`, `dequeue`, `frente`, `estaVacia`, `tamanio` | O(1) |
| | `recorrer`, `contiene` | O(n) |
| ColaPrioridadRenovaciones | `encolar` (sift-up), `desencolar` (sift-down) | O(log n) |
| | `frente` | O(1) |
| | `recorrerPorPrioridad` (heapsort sobre copia) | O(n log n) |
| | crecimiento del arreglo (duplicar) | O(n) ocasional, O(1) amortizado |
| ArbolProgramas | `buscar`, `buscarPorId`, `insertar` (localiza al padre), `eliminarHoja`, `idsDelSubarbol` | O(n) |
| | `altura`, `preorden`, `inorden`, `postorden`, `reporteEstructura`, `conteoPorPrograma` | O(n) |
| ArbolBinarioBusqueda | `insertar`, `eliminar`, `buscar` | O(h): O(log n) equilibrado, O(n) degenerado |
| | `buscarPorPrefijo` (k coincidencias) | O(h + k) |
| | `inorden`, `preorden`, `postorden`, `altura` | O(n) |
| | carga inicial por medianas / importar padrón en preorden | O(n log n) / O(n·h) |
| ArbolAVLSuscripciones | `insertar`, `eliminar`, `buscar` | O(log n) garantizado |
| | rotaciones simples y dobles, `factorEquilibrio` | O(1) por rotación |
| | `inorden`, `preorden`, `postorden`, `valoresEnOrden`, `estaBalanceado`, `dibujar` | O(n) |
| GrafoDirigido | `agregarVertice` | O(V) |
| | `agregarArista`, `existeArista`, `adyacentes` | O(V + grado) |
| | `alcanzablesDesde` (BFS) | O(V + E) |

## 4. Diagramas

- Diagrama de clases (PlantUML): [`diagrama_clases.puml`](diagrama_clases.puml)
- Modelo entidad-relación de la base de datos (PlantUML): [`modelo_bd.puml`](modelo_bd.puml)

Para generar las imágenes: `plantuml docs/*.puml` (o pegar el contenido en https://www.plantuml.com/plantuml).

## 5. Capítulo 13 — Pruebas

Pruebas automatizadas con JUnit 5 en `src/test/java/com/yaku/estructuras/` (una clase por estructura:
inserción, eliminación, búsqueda con y sin resultado, recorridos y estructura vacía; en el AVL, inserciones
ascendentes, descendentes y los casos LR y RL verificando |FE| ≤ 1) y una prueba de integración de
repositorios y servicios contra H2 en memoria (`jdbc:h2:mem:`) en
`src/test/java/com/yaku/repository/RepositoriosH2IntegracionTest.java`.

Resultados reales de `mvn test`:

| N.° | Funcionalidad | Estructura | Entrada | Resultado esperado | Resultado obtenido |
|---|---|---|---|---|---|
| 1 | Insertar paquete | CatalogoPaquetes | Insertar 'Intensivo 36' en catalogo con 2 paquetes | tamanio 3 y queda en la posicion 2 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 2 | Insertar en arreglo lleno | CatalogoPaquetes | Insertar 3 paquetes en catalogo de capacidad 4 con 2 | los 2 primeros entran, el tercero devuelve false | Correcto ✔ — coincide con lo esperado (1 ms) |
| 3 | Actualizar paquete | CatalogoPaquetes | actualizar(0, 'Estandar 12' a S/ 110) | la posicion 0 cambia de precio y devuelve el anterior | Correcto ✔ — coincide con lo esperado (1 ms) |
| 4 | Eliminar con desplazamiento | CatalogoPaquetes | eliminar(0) en [E12, E24, I36] | queda [E24, I36] sin huecos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 5 | Eliminar indice invalido | CatalogoPaquetes | eliminar(5) en catalogo de 2 | IndexOutOfBoundsException | Correcto ✔ — coincide con lo esperado (5 ms) |
| 6 | Busqueda secuencial existente | CatalogoPaquetes | buscarPorClases(24) y buscarPorNombre('estandar 12') | indices 1 y 0 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 7 | Busqueda secuencial inexistente | CatalogoPaquetes | buscarPorClases(99) y buscarPorNombre('Verano') | -1 en ambos casos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 8 | Recorrer arreglo | CatalogoPaquetes | recorrer() en catalogo de 2 | arreglo de tamanio exacto 2 en orden de insercion | Correcto ✔ — coincide con lo esperado (1 ms) |
| 9 | Copia manual independiente | CatalogoPaquetes | copiar() y luego eliminar(0) en la copia | el original conserva sus 2 paquetes | Correcto ✔ — coincide con lo esperado (1 ms) |
| 10 | Comparar y ordenar por precio por clase | CatalogoPaquetes | [E12 S/10, E24 S/8.33, X S/15] | E24 < E12 y el orden queda [E24, E12, X] | Correcto ✔ — coincide con lo esperado (0 ms) |
| 11 | Fusion de catalogos | CatalogoPaquetes | [E12, E24] fusionar [E24, Verano 16] | [E12, E24, Verano 16] sin duplicados y originales intactos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 12 | Catalogo vacio | CatalogoPaquetes | recorrer() e indiceMejorPrecio() en catalogo nuevo | arreglo vacio y -1 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 13 | Ocupar cupos | MatrizHorarios (int[6][4], 6 cupos por celda) | 3 alumnos en lunes 07:00 (0,0) | ocupados 3, libres 3, la celda no esta llena | Correcto ✔ — coincide con lo esperado (1 ms) |
| 14 | Celda llena | MatrizHorarios (int[6][4], 6 cupos por celda) | 7 alumnos en sabado 18:00 (5,3) | los 6 primeros entran, el 7.o devuelve false y la celda queda llena | Correcto ✔ — coincide con lo esperado (1 ms) |
| 15 | Liberar cupo | MatrizHorarios (int[6][4], 6 cupos por celda) | ocupar (2,1) dos veces y liberar tres veces | true, true, false; queda en 0 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 16 | Recorrido por fila (dia) | MatrizHorarios (int[6][4], 6 cupos por celda) | lunes: 2 en turno 0, 1 en turno 3 | filaDelDia(0) = [2,0,0,1]; ocupacionPorDia()[0] = 3 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 17 | Recorrido por columna y turno mas lleno | MatrizHorarios (int[6][4], 6 cupos por celda) | turno 3 en lunes, martes y viernes; turno 1 en jueves | ocupacionPorTurno = [0,1,0,3]; turnoMasLleno = 3; total 4 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 18 | Matriz vacia y limpiar | MatrizHorarios (int[6][4], 6 cupos por celda) | matriz nueva; ocupar y limpiar() | turnoMasLleno -1, total 0, todas las celdas en 0 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 19 | Indices fuera de rango | MatrizHorarios (int[6][4], 6 cupos por celda) | ocupar(6,0), ocupar(0,4), filaDelDia(-1) | IndexOutOfBoundsException | Correcto ✔ — coincide con lo esperado (2 ms) |
| 20 | Insercion al final | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | insertar ids 3, 1, 2 | recorrer() = [3, 1, 2] y tamanio 3 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 21 | Eliminar por id (cabeza, medio, cola) | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | eliminarPorId(3), (2) y luego insertar 9 | [1] y luego [1, 9] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 22 | Eliminar id inexistente | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | eliminarPorId(99) | false y la lista no cambia | Correcto ✔ — coincide con lo esperado (1 ms) |
| 23 | Busqueda secuencial existente | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | buscarPorEstudiante('EST001') y buscarPorId(1) | ids [3, 2] y el registro de EST002 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 24 | Busqueda secuencial inexistente | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | buscarPorEstudiante('EST999') y buscarPorId(77) | arreglo vacio y null | Correcto ✔ — coincide con lo esperado (6 ms) |
| 25 | Ordenar por id (insercion sobre nodos) | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | ids [3, 1, 2] | [1, 2, 3] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 26 | Ordenar por hora | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | horas 10:30, 09:00, 08:15 | ids [2, 1, 3] (08:15, 09:00, 10:30) | Correcto ✔ — coincide con lo esperado (1 ms) |
| 27 | Lista vacia | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | recorrer, ordenar y eliminar en lista nueva | arreglo vacio, sin errores y false | Correcto ✔ — coincide con lo esperado (1 ms) |
| 28 | Ordenar por alumno | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | [#3 EST001 10:30, #1 EST002 09:00, #2 EST001 08:15]; EST001 = 'Quispe', EST002 = 'Castro' | [#1 (Castro), #2 (Quispe 08:15), #3 (Quispe 10:30)]; la clave se calcula una vez por nodo | Correcto ✔ — coincide con lo esperado (1 ms) |
| 29 | Insertar al final y recorrer en ambos sentidos | ListaDobleHistorial | insertar ids 1, 2, 3 | adelante [1,2,3] y atras [3,2,1] | Correcto ✔ — coincide con lo esperado (0 ms) |
| 30 | Avanzar con cursor | ListaDobleHistorial | cursor en 1, avanzar() x3 | 2, 3 y el tercer avance devuelve false (sigue en 3) | Correcto ✔ — coincide con lo esperado (0 ms) |
| 31 | Retroceder con cursor | ListaDobleHistorial | irAlFinal() y retroceder() x3 | 2, 1 y el tercer retroceso devuelve false | Correcto ✔ — coincide con lo esperado (1 ms) |
| 32 | Ir al inicio / al final | ListaDobleHistorial | irAlFinal() e irAlInicio() | actual = 3 (pos. 3) y luego 1 (pos. 1) | Correcto ✔ — coincide con lo esperado (1 ms) |
| 33 | Historial vacio | ListaDobleHistorial | actual(), avanzar(), retroceder() en lista nueva | null, false, false y recorridos vacios | Correcto ✔ — coincide con lo esperado (0 ms) |
| 34 | Push y peek | PilaAcciones | push('Registro EST001'), push('Edicion EST002') | peek = 'Edicion EST002' y tamanio 2 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 35 | Orden LIFO con pop | PilaAcciones | push A, B, C y pop x3 | C, B, A y la pila queda vacia | Correcto ✔ — coincide con lo esperado (1 ms) |
| 36 | Pila vacia | PilaAcciones | pop() y peek() sobre pila nueva | IllegalStateException en ambos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 37 | Visualizar y recorrer sin modificar | PilaAcciones | push A, B y visualizar() | 'CIMA → [B] → [A] → FONDO', arreglo [B, A] y tamanio 2 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 38 | Enqueue y frente | ColaRecepcion | enqueue EST001, EST002, EST003 | frente = EST001 y tamanio 3 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 39 | Orden FIFO con dequeue | ColaRecepcion | enqueue A, B, C y dequeue x3 | A, B, C y la cola queda vacia | Correcto ✔ — coincide con lo esperado (1 ms) |
| 40 | Cola vacia | ColaRecepcion | dequeue() y frente() sobre cola nueva | IllegalStateException en ambos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 41 | Recorrer y buscar sin modificar | ColaRecepcion | cola [A, B] y contiene('B') / contiene('Z') | arreglo [A, B], true, false y tamanio 2 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 42 | Prioridad por menor saldo | ColaPrioridadRenovaciones | encolar saldos 3, 0, 2, 1 | desencolar da 0, 1, 2, 3 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 43 | Empate de saldo y crecimiento del arreglo | ColaPrioridadRenovaciones | 20 suscripciones en heap de capacidad 2 (saldos repetidos) | sale ordenado por saldo y luego por id | Correcto ✔ — coincide con lo esperado (1 ms) |
| 44 | Recorrer por prioridad sin vaciar | ColaPrioridadRenovaciones | saldos 2, 1, 3 y recorrerPorPrioridad() | [1, 2, 3] y tamanio sigue en 3 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 45 | Empate de saldo: AGOTADA antes que ACTIVA | ColaPrioridadRenovaciones | ACTIVA id 1 con 0 clases, AGOTADA id 9 con 0 clases, ACTIVA id 2 con 1 | sale primero la AGOTADA (id 9), luego id 1 y despues id 2 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 46 | Cola de prioridad vacia | ColaPrioridadRenovaciones | desencolar() y frente() sobre cola nueva | IllegalStateException | Correcto ✔ — coincide con lo esperado (1 ms) |
| 47 | Construccion e insercion | ArbolProgramas | arbol Yaku + insertar(Avanzado(9), 10, 'Master', IZQUIERDO) | 9 → 10 nodos; altura 4; Master es hijo izquierdo de Avanzado | Correcto ✔ — coincide con lo esperado (1 ms) |
| 48 | Insercion invalida | ArbolProgramas | lado ocupado, padre inexistente, nombre e id repetidos | false en los cuatro casos y tamanio 9 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 49 | Busqueda existente e inexistente | ArbolProgramas | buscar('intermedio'), buscarPorId(8), buscar('Natación Libre') | nodo Intermedio, nodo Aprendizaje, null | Correcto ✔ — coincide con lo esperado (1 ms) |
| 50 | Recorridos | ArbolProgramas | preorden, inorden y postorden del arbol Yaku | pre [General, Formativo, Iniciación, Básico, Intermedio, Perfecc., Adultos, Aprendizaje, Avanzado]; in [Básico, Iniciación, Intermedio, Formativo, ...]; post termina en General | Correcto ✔ — coincide con lo esperado (1 ms) |
| 51 | Subarbol para filtrar alumnos | ArbolProgramas | idsDelSubarbol(Formativo=2) e idsDelSubarbol(99) | [2, 4, 6, 7, 5] (busqueda + preorden) y arreglo vacio | Correcto ✔ — coincide con lo esperado (2 ms) |
| 52 | Reporte (preorden) y conteo por programa (postorden) | ArbolProgramas | alumnos: Básico 3, Intermedio 1, Perfecc. 2, Aprendizaje 4 | reporte indentado de 9 lineas; Iniciación 4, Formativo 6, Adultos 4, General 10 | Correcto ✔ — coincide con lo esperado (5 ms) |
| 53 | Eliminar nivel hoja | ArbolProgramas | eliminarHoja(Básico=6), (Iniciación=4, no hoja), (raiz=1), (99) | true, false, false, false; 8 nodos; Iniciación ya no tiene hijo izquierdo | Correcto ✔ — coincide con lo esperado (1 ms) |
| 54 | Arbol vacio | ArbolProgramas | arbol nuevo: altura, recorridos, buscar, eliminarHoja; luego insertarRaiz dos veces | 0, arreglos vacios, null, false; true y false | Correcto ✔ — coincide con lo esperado (0 ms) |
| 55 | Insercion y recorrido inorden | ArbolBinarioBusqueda | insertar mendoza, castro, torres, abad, flores, ramos, vargas | inorden alfabetico y tamanio 7 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 56 | Recorridos preorden y postorden | ArbolBinarioBusqueda | mismo arbol | pre [mendoza, castro, abad, flores, torres, ramos, vargas] y post [abad, flores, castro, ramos, vargas, torres, mendoza] | Correcto ✔ — coincide con lo esperado (0 ms) |
| 57 | Busqueda existente e inexistente | ArbolBinarioBusqueda | buscar('flores'), buscar('zapata'), prefijo 'ca' / 'x' | 'flores', null, [castro], [] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 58 | Eliminar nodo con dos hijos | ArbolBinarioBusqueda | eliminar('castro') y eliminar('zapata') | true (inorden sigue ordenado sin castro) y false | Correcto ✔ — coincide con lo esperado (0 ms) |
| 59 | Altura y posiciones de dibujo | ArbolBinarioBusqueda | arbol balanceado de 7 nodos | altura 3 y raiz 'mendoza' en columna 3, nivel 0 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 60 | ABB vacio | ArbolBinarioBusqueda | recorridos, altura y buscar en arbol nuevo | arreglos vacios, altura 0 y null | Correcto ✔ — coincide con lo esperado (1 ms) |
| 61 | Inserciones ascendentes (caso RR) | ArbolAVLSuscripciones | insertar EST010..EST050 en orden ascendente (codigos correlativos) | rotaciones simples izquierda en EST010 y EST030; |FE|<=1; inorden ordenado; raiz EST020 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 62 | Inserciones descendentes (caso LL) | ArbolAVLSuscripciones | insertar 50,40,30 | 'Rotación simple derecha en nodo EST050'; raiz 40; |FE|<=1 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 63 | Rotacion doble izquierda-derecha (caso LR) | ArbolAVLSuscripciones | insertar EST030, EST010, EST020 | una rotacion doble LR en EST030; raiz EST020; |FE|<=1 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 64 | Rotacion doble derecha-izquierda (caso RL) | ArbolAVLSuscripciones | insertar EST010, EST030, EST020 | una rotacion doble RL en EST010; raiz EST020; |FE|<=1 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 65 | Secuencia grande ordenada | ArbolAVLSuscripciones | insertar EST0001..EST1000 en orden ascendente | |FE|<=1 en todo nodo y altura <= 1.44·log2(1001) (≈14) | Correcto ✔ — coincide con lo esperado (16 ms) |
| 66 | Eliminacion con rebalanceo | ArbolAVLSuscripciones | arbol 20,10,30,40 y eliminar(10) | 'Rotación simple izquierda en nodo EST020'; inorden [20,30,40]; |FE|<=1 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 67 | Eliminacion de nodo con dos hijos e inexistente | ArbolAVLSuscripciones | EST0001..EST0015 y eliminar EST0008 (raiz), EST0004, EST0012 y EST0099 | true x3, false; |FE|<=1 tras cada paso | Correcto ✔ — coincide con lo esperado (4 ms) |
| 68 | Busqueda existente e inexistente | ArbolAVLSuscripciones | buscar(EST030) y buscar(EST035) en EST010..EST050 | suscripcion de EST030 y null | Correcto ✔ — coincide con lo esperado (1 ms) |
| 69 | Recorridos inorden, preorden, postorden y valores | ArbolAVLSuscripciones | EST010..EST050 | post [EST010, EST030, EST050, EST040, EST020], valores ordenados por codigo | Correcto ✔ — coincide con lo esperado (8 ms) |
| 70 | AVL vacio | ArbolAVLSuscripciones | altura, recorridos, buscar y eliminar en arbol nuevo | 0, arreglos vacios, null y false | Correcto ✔ — coincide con lo esperado (2 ms) |
| 71 | Insertar vertices y aristas | GrafoDirigido | aristas A→B, A→C, B→D, C→D (+A→B repetida) y vertice E | 5 vertices y 4 aristas (sin duplicar) | Correcto ✔ — coincide con lo esperado (1 ms) |
| 72 | Buscar arista existente e inexistente | GrafoDirigido | existeArista(A,B), (B,A), (X,A) | true, false, false | Correcto ✔ — coincide con lo esperado (1 ms) |
| 73 | Recorrido BFS con cola propia | GrafoDirigido | alcanzablesDesde('A') y desde 'E' | [B, C, D] y [] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 74 | Maquina de estados de suscripcion | GrafoDirigido | grafo ACTIVA/AGOTADA/CANCELADA y BFS desde CANCELADA | CANCELADA→ACTIVA permitido, CANCELADA→AGOTADA no; alcanza [ACTIVA, AGOTADA] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 75 | CRUD de estudiantes (JDBC) | Repositorios JDBC y servicios sobre H2 en memoria | guardar 2, actualizar EST002, buscar EST999, eliminar EST001 | datos persistidos, null, ultimo id EST002 | Correcto ✔ — coincide con lo esperado (15 ms) |
| 76 | Suscripciones y asistencias (JDBC) | Repositorios JDBC y servicios sobre H2 en memoria | guardar suscripcion y 3 asistencias de EST001 | id generado, listarPorFecha por id, listarPorEstudiante por fecha/hora, contar = 3 | Correcto ✔ — coincide con lo esperado (14 ms) |
| 77 | Horarios y MatrizHorarios | Repositorios JDBC y servicios sobre H2 en memoria | 7 alumnos piden lunes 07:00 (cupo 6); quitar uno; horario de alumno inexistente | 6 guardados y el 7.o CELDA_LLENA; al liberar entra; FK lanza RepositorioException | Correcto ✔ — coincide con lo esperado (266 ms) |
| 78 | Arbol de programas desde la BD | Repositorios JDBC y servicios sobre H2 en memoria | tabla vacia o sembrada; alumnos en Basico y Avanzado; agregar 'Master' bajo Avanzado; eliminar niveles | arbol de 9 nodos; filtro Formativo = subarbol; conteo postorden; Master persiste al reconstruir; no se elimina nivel con alumnos | Correcto ✔ — coincide con lo esperado (32 ms) |
| 79 | Historial del alumno (lista doble) | Repositorios JDBC y servicios sobre H2 en memoria | EST001 abona 5 y asiste 3 dias (1/12, 2/12 y hoy); navegar | 3 nodos en orden de fecha; cursor en la ultima; retroceder/avanzar/inicio; resumen 3 asistencias, 5 abonadas, saldo 2 | Correcto ✔ — coincide con lo esperado (19 ms) |
| 80 | Bug FK al eliminar estudiante | Repositorios JDBC y servicios sobre H2 en memoria | eliminar alumno con suscripcion CANCELADA / con asistencias / con horario / sin nada | TIENE_REGISTROS_ASOCIADOS x3 (sin excepcion) y ELIMINADO | Correcto ✔ — coincide con lo esperado (13 ms) |
| 81 | Deshacer con PilaAcciones | Repositorios JDBC y servicios sobre H2 en memoria | eliminar EST002 y deshacer; registrar EST003 con suscripcion y deshacer | EST002 restaurado; el 2.o deshacer falla y la accion sigue en la pila | Correcto ✔ — coincide con lo esperado (17 ms) |
| 82 | Catalogo de paquetes persistido (arreglo) | Repositorios JDBC y servicios sobre H2 en memoria | tabla vacia; agregar 'Verano 16'; eliminar pos. 0; llenar hasta 10; deshacer | 3 estandar al iniciar; se recarga igual desde la BD; desplazamiento; CATALOGO_LLENO; copia restaurada | Correcto ✔ — coincide con lo esperado (19 ms) |
| 83 | Asistencias del dia en lista enlazada | Repositorios JDBC y servicios sobre H2 en memoria | registrar EST001 y EST002, ordenar por id, buscar EST002, anular la de EST001 (quedo AGOTADA) y deshacer | lista con 2, 1 tras anular; clase devuelta y ACTIVA; al deshacer vuelve el registro y se descuenta otra vez | Correcto ✔ — coincide con lo esperado (17 ms) |
| 84 | Indice de saldos AVL por codigo | Repositorios JDBC y servicios sobre H2 en memoria | 5 alumnos con saldo cargados en orden ascendente, descendente y por fecha | consultas sin ir a la BD; 2 rotaciones en asc y en desc; |FE|<=1 en todos los ordenes | Correcto ✔ — coincide con lo esperado (9 ms) |
| 85 | Deshacer abonos con la pila | Repositorios JDBC y servicios sobre H2 en memoria | abono que crea la suscripcion; recarga de una AGOTADA; abono ya usado | se elimina la suscripcion; vuelve a AGOTADA con 0; IllegalStateException y la accion queda en la pila | Correcto ✔ — coincide con lo esperado (17 ms) |
| 86 | Servicios con estructuras (AVL, colas, listas) | Repositorios JDBC y servicios sobre H2 en memoria | abonar, cancelar, fila de recepcion: llegadas, duplicado, frente, atender x3 (el ultimo sin saldo) | orden FIFO, YA_EN_FILA, clase descontada, sin saldo sale igual; lista del dia con 2 e historial con 1 | Correcto ✔ — coincide con lo esperado (11 ms) |
| 87 | padronPreorden(Path) | Repositorios JDBC y servicios sobre H2 en memoria |  |  | Correcto ✔ — coincide con lo esperado (58 ms) |

**Total: 87 casos, 87 correctos, 0 fallidos.**

## 6. Notas para la sustentación

- **Regla del curso**: en `com.yaku.estructuras` no hay ninguna importación de `java.util` salvo
  `java.util.function` (interfaces funcionales `Function`, `IntFunction`, `Predicate` y `ToIntFunction`,
  para crear los arreglos `T[]` y pasar criterios). Los recorridos devuelven arreglos propios. En `service/` y
  `ui/` no hay `stream()`, `List.sort` ni `Comparator`: todo orden sale de una estructura propia (inorden del
  ABB, heap, inserción sobre nodos) o del `ORDER BY` con el que el repositorio entrega las filas.
- **Bug corregido**: eliminar un alumno con suscripción AGOTADA o CANCELADA, con asistencias o con horario
  fallaba por clave foránea. Ahora `EstudianteService.eliminar` devuelve `TIENE_REGISTROS_ASOCIADOS` y la
  interfaz muestra qué registros lo impiden. El deshacer consulta la cima (`peek`), revierte y solo entonces
  desapila (`pop`), así que una reversión imposible no pierde la acción.
- **Persistencia**: catálogo (`paquetes`), horarios (`horarios`) y programas (`programas`, con
  `estudiantes.nivel_id`) se guardan en la base de datos y las estructuras se reconstruyen desde ella al
  iniciar. Solo la fila de recepción vive en memoria (se reinicia cada día) y la pila de deshacer dura la sesión.
- **Clases abonadas** (historial): saldo actual + asistencias registradas. Es exacto porque la única forma de
  consumir una clase es registrar una asistencia y anularla la devuelve.
- **Datos de demostración**: `mvn -q compile exec:java@seed` (borra y recarga la base local: 20 alumnos con
  nivel, 18 suscripciones, historial de varias semanas, horarios con un turno lleno hoy y catálogo estándar).
- **Ejecución**: GUI con `mvn javafx:run`; consola con `mvn exec:java`; el jar abre la GUI (`com.yaku.ui.AppFX`).
  JavaFX 24 requiere un JDK 22 o superior para ejecutar la interfaz gráfica.
