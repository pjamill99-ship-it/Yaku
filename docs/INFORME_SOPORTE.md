# Yaku — Documento de soporte para el informe

Sistema de gestión de una academia de natación (Java 17, JavaFX 24, H2 embebida, Maven).
Este documento reúne el material de los capítulos 11 (estructuras de datos) y 13 (pruebas),
la complejidad de cada operación y los diagramas del sistema.

## 1. Arquitectura: Base de datos → Objetos → Estructuras → Algoritmos → Interfaz

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Base de datos | `schema.sql`, `com.yaku.db` | Tablas `estudiantes`, `suscripciones`, `asistencias` y `carriles` en H2 (`./data/yaku`). |
| Objetos | `com.yaku.model`, `com.yaku.repository` | Los repositorios JDBC convierten cada fila en un objeto (`Estudiante`, `Suscripcion`, `RegistroAsistencia`, `AsignacionCarril`). Es el único lugar donde se usa `java.util.List`, solo para transportar los resultados. |
| Estructuras de datos | `com.yaku.estructuras` | Implementación propia con nodos y arreglos; **no usa `java.util`** (solo las interfaces funcionales de `java.util.function` para pasar fábricas de arreglos y criterios). |
| Algoritmos | `com.yaku.service` | Los servicios cargan los objetos en las estructuras al iniciar o en cada consulta, y aplican sobre ellas búsquedas, ordenamientos, recorridos y validaciones. Sin `stream().sorted()`, `List.sort` ni `Comparator`. |
| Interfaz gráfica | `com.yaku.ui` | JavaFX. Las vistas consumen las estructuras (arreglos y recorridos) y solo usan `FXCollections` para llenar los controles. |

Flujo típico: `SuscripcionService` lee las filas de `suscripciones` (`SuscripcionRepositorySQL`) → crea los
objetos `Suscripcion` → los inserta en el `ArbolAVLSuscripciones` → la búsqueda por N.º, el listado ordenado
y el filtro de saldo bajo recorren el AVL → `InicioVista` y `SuscripcionesVista` muestran el resultado.

## 2. Capítulo 11 — Estructuras de datos utilizadas

| Estructura | Información gestionada | Funcionalidad | Clase / archivo | Justificación |
|---|---|---|---|---|
| Arreglo unidimensional (capacidad fija 10 + contador) | Paquetes de clases (nombre, clases, precio) | Catálogo que ven Suscripciones, el diálogo de abono y la consola; "Gestionar catálogo": agregar, editar, eliminar, buscar por clases, ordenar por S/ por clase, importar promociones (fusión) | `estructuras/CatalogoPaquetes.java` | El catálogo es pequeño y de tamaño acotado; el acceso por índice es O(1) y permite mostrar las operaciones clásicas de arreglos (desplazamiento al eliminar, búsqueda secuencial, copia manual, fusión). |
| Arreglo bidimensional (matriz `String[6][4]`) | Reserva de carril por día (lunes–sábado) y turno (4) | Grilla 6×4 en Asistencias: reservar o liberar con un clic; ocupación por día y por turno | `estructuras/MatrizCarriles.java`, `service/CarrilService.java`, `ui/CarrilesPanel.java`, tabla `carriles` | El horario es una tabla de dimensiones fijas; la matriz da acceso directo O(1) a la celda `[día][turno]` y permite recorridos por filas y por columnas. |
| TAD (interfaz) | Operaciones sobre registros de asistencia | Contrato de la colección de asistencias del día | `estructuras/TAD_GestionAsistencia.java` | Separa el *qué* (operaciones) del *cómo* (implementación), de modo que la lista podría sustituirse sin cambiar el código cliente. |
| Lista enlazada simple | Asistencias del día | Tablas "Registradas hoy" (Asistencias) y "Asistencias de hoy" (Inicio), ordenadas por hora con ordenamiento propio | `estructuras/ListaEnlazadaAsistencias.java`, `AsistenciaService.listarDelDia()` | La cantidad de asistencias varía; insertar al final es O(1) con puntero a la cola y el ordenamiento por inserción reenlaza nodos sin copiar datos. |
| Lista doblemente enlazada con cursor | Historial de asistencias de un alumno | Panel "Historial del alumno": botones ◀ Anterior / Siguiente ▶, primero/último y recorridos en ambos sentidos | `estructuras/ListaDobleHistorial.java`, `AsistenciaService.historialDe()`, `ui/HistorialAlumnoPanel.java` | La navegación es secuencial en los dos sentidos; con el enlace `anterior` retroceder es O(1) (en una lista simple sería O(n)). |
| Pila (LIFO) | Acciones reversibles (registrar, editar y eliminar alumno) | "Deshacer la última acción" y vista Historial con el contenido de la pila | `estructuras/Pila.java`, `estructuras/PilaAcciones.java`, `service/GestorDeshacer.java`, `ui/HistorialVista.java` | Deshacer siempre revierte la acción más reciente: es exactamente la política LIFO; push/pop/peek son O(1). |
| Cola (FIFO) | Alumnos que llegan a la recepción | "Llega alumno" (enqueue) y "Atender siguiente" (dequeue + registro de asistencia, que valida la suscripción y descuenta una clase) | `estructuras/ColaRecepcion.java`, `AsistenciaService.llegaAlumno/atenderSiguiente`, `ui/RecepcionPanel.java` | Se atiende por orden de llegada; encolar y desencolar son O(1). También se reutiliza como cola del BFS del grafo. |
| Cola de prioridad (montículo binario de mínimos sobre arreglo) | Suscripciones con saldo ≤ 3 clases | "Suscripciones por renovar" (Inicio) y reporte de saldo bajo (consola): sale primero la que tiene menos clases | `estructuras/ColaPrioridadRenovaciones.java`, `SuscripcionService.listarConSaldoBajo()` | La prioridad (menor saldo) define el orden de atención; el heap inserta y extrae en O(log n) y reemplaza al `stream().sorted()`. |
| Árbol binario | Programas y niveles de la academia | Pestaña Estructuras: árbol dibujado, preorden/inorden/postorden, insertar nivel, buscar, eliminar subárbol | `estructuras/ArbolProgramas.java`, `estructuras/NodoPrograma.java`, `service/ProgramaService.java` | La oferta académica es jerárquica (programa → subprograma → nivel) con a lo sumo dos ramas por nodo. |
| Árbol binario de búsqueda (ABB) | Índice de estudiantes por "apellido nombre id" | Listado ordenado (inorden) y búsqueda por prefijo en Estudiantes; tabla de Suscripciones ordenada; dibujo y recorridos en Estructuras | `estructuras/ArbolBinarioBusqueda.java`, `service/EstudianteService.java` | Mantiene a los alumnos ordenados ante altas, bajas y ediciones sin reordenar; la búsqueda por prefijo poda ramas. Se carga insertando medianas para que no degenere. |
| Árbol AVL | Suscripciones indexadas por id | Búsqueda por N.º de suscripción (Suscripciones), listado por id, filtro de saldo bajo; demo AVL e índice real en Estructuras | `estructuras/ArbolAVLSuscripciones.java`, `service/SuscripcionService.java` | Los ids llegan en orden creciente (AUTO_INCREMENT): un ABB común degeneraría en lista; el AVL se rebalancea con rotaciones y garantiza O(log n). |
| Grafo dirigido (listas de adyacencia) | Estados de una suscripción y transiciones permitidas | Validación de cada cambio de estado (máquina de estados); adyacencia y BFS en Estructuras | `estructuras/GrafoDirigido.java`, `service/MaquinaEstadosSuscripcion.java` | Las transiciones forman un grafo dirigido (CANCELADA → ACTIVA sí, CANCELADA → AGOTADA no); consultar una arista es directo y el BFS da los estados alcanzables. |

## 3. Complejidad (Big-O) de las operaciones

n = cantidad de elementos de la estructura; h = altura del árbol; V/E = vértices/aristas.

| Estructura | Operación | Complejidad |
|---|---|---|
| CatalogoPaquetes | `insertar`, `actualizar`, `obtener` | O(1) |
| | `eliminar` (desplazamiento) | O(n) |
| | `buscarPorClases`, `buscarPorNombre`, `recorrer`, `copiar`, `indiceMejorPrecio` | O(n) |
| | `ordenarPorPrecioPorClase` (inserción) | O(n²) peor caso, O(n) si ya está ordenado |
| | `fusionar` (n + m elementos, sin duplicados) | O(n·m) |
| MatrizCarriles (F = 6 filas, C = 4 columnas) | `asignar`, `liberar`, `consultar` | O(1) |
| | `turnosLibresDelDia` | O(C) |
| | `ocupacionPorDia`, `ocupacionPorTurno`, `totalOcupados` | O(F·C) |
| ListaEnlazadaAsistencias | `insertar` (al final, con puntero a la cola) | O(1) |
| | `eliminarPorId`, `buscarPorId`, `buscarPorEstudiante`, `recorrer` | O(n) |
| | `ordenarPorId`, `ordenarPorHora` (inserción sobre nodos) | O(n²), memoria extra O(1) |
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
| ArbolProgramas | `buscar`, `insertar` (localiza al padre), `eliminar` (subárbol) | O(n) |
| | `altura`, `preorden`, `inorden`, `postorden`, `dibujar` | O(n) |
| ArbolBinarioBusqueda | `insertar`, `eliminar`, `buscar` | O(h): O(log n) equilibrado, O(n) degenerado |
| | `buscarPorPrefijo` (k coincidencias) | O(h + k) |
| | `enOrden`, `preorden`, `postorden`, `altura`, `dibujar` | O(n) |
| | carga inicial por medianas | O(n log n) |
| ArbolAVLSuscripciones | `insertar`, `eliminar`, `buscar` | O(log n) garantizado |
| | `rotarDerecha`, `rotarIzquierda`, rotaciones dobles, `factorEquilibrio`, `altura` | O(1) |
| | `inorden`, `preorden`, `postorden`, `valoresEnOrden`, `estaBalanceado` | O(n) |
| GrafoDirigido | `agregarVertice` | O(V) |
| | `agregarArista`, `existeArista`, `adyacentes` | O(V + grado) |
| | `alcanzablesDesde` (BFS) | O(V + E) |

## 4. Diagramas

- Diagrama de clases (PlantUML): [`diagrama_clases.puml`](diagrama_clases.puml)
- Modelo entidad-relación de la base de datos (PlantUML): [`modelo_bd.puml`](modelo_bd.puml)

Para generar las imágenes: `plantuml docs/*.puml` (o pegar el contenido en https://www.plantuml.com/plantuml).

## 5. Capítulo 13 — Pruebas

Pruebas automatizadas con JUnit 5 en `src/test/java/com/yaku/estructuras/` (una clase por estructura) y una
prueba de integración de repositorios y servicios contra H2 en memoria (`jdbc:h2:mem:`) en
`src/test/java/com/yaku/repository/RepositoriosH2IntegracionTest.java`.

Resultados obtenidos al ejecutar `mvn test` el 3 de diciembre de 2026 (JDK 21, Maven 3.10, JUnit 5.11.4). La tabla se generó a partir de los informes de Surefire (`target/surefire-reports`).

| N.° | Funcionalidad | Estructura | Entrada | Resultado esperado | Resultado obtenido |
|---|---|---|---|---|---|
| 1 | Insertar paquete | CatalogoPaquetes | Insertar 'Intensivo 36' en catalogo con 2 paquetes | tamanio 3 y queda en la posicion 2 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 2 | Insertar en arreglo lleno | CatalogoPaquetes | Insertar 3 paquetes en catalogo de capacidad 4 con 2 | los 2 primeros entran, el tercero devuelve false | Correcto ✔ — coincide con lo esperado (1 ms) |
| 3 | Actualizar paquete | CatalogoPaquetes | actualizar(0, 'Estandar 12' a S/ 110) | la posicion 0 cambia de precio y devuelve el anterior | Correcto ✔ — coincide con lo esperado (1 ms) |
| 4 | Eliminar con desplazamiento | CatalogoPaquetes | eliminar(0) en [E12, E24, I36] | queda [E24, I36] sin huecos | Correcto ✔ — coincide con lo esperado (0 ms) |
| 5 | Eliminar indice invalido | CatalogoPaquetes | eliminar(5) en catalogo de 2 | IndexOutOfBoundsException | Correcto ✔ — coincide con lo esperado (3 ms) |
| 6 | Busqueda secuencial existente | CatalogoPaquetes | buscarPorClases(24) y buscarPorNombre('estandar 12') | indices 1 y 0 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 7 | Busqueda secuencial inexistente | CatalogoPaquetes | buscarPorClases(99) y buscarPorNombre('Verano') | -1 en ambos casos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 8 | Recorrer arreglo | CatalogoPaquetes | recorrer() en catalogo de 2 | arreglo de tamanio exacto 2 en orden de insercion | Correcto ✔ — coincide con lo esperado (1 ms) |
| 9 | Copia manual independiente | CatalogoPaquetes | copiar() y luego eliminar(0) en la copia | el original conserva sus 2 paquetes | Correcto ✔ — coincide con lo esperado (1 ms) |
| 10 | Comparar y ordenar por precio por clase | CatalogoPaquetes | [E12 S/10, E24 S/8.33, X S/15] | E24 < E12 y el orden queda [E24, E12, X] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 11 | Fusion de catalogos | CatalogoPaquetes | [E12, E24] fusionar [E24, Verano 16] | [E12, E24, Verano 16] sin duplicados y originales intactos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 12 | Catalogo vacio | CatalogoPaquetes | recorrer() e indiceMejorPrecio() en catalogo nuevo | arreglo vacio y -1 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 13 | Asignar carril | MatrizCarriles | asignar(0, 1, 'EST001') en matriz vacia | true y consultar(0,1) = 'EST001' | Correcto ✔ — coincide con lo esperado (0 ms) |
| 14 | Asignar celda ocupada | MatrizCarriles | asignar(0,1,'EST002') sobre celda de EST001 | false y la celda conserva EST001 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 15 | Liberar carril | MatrizCarriles | liberar(0,1) con EST001 y luego liberar(0,1) otra vez | devuelve 'EST001' y luego null | Correcto ✔ — coincide con lo esperado (0 ms) |
| 16 | Turnos libres del dia | MatrizCarriles | Lunes con turnos 0 y 2 ocupados | [1, 3] | Correcto ✔ — coincide con lo esperado (0 ms) |
| 17 | Recorrido por filas y por columnas | MatrizCarriles | (0,0),(0,2),(3,2) ocupadas | porDia=[2,0,0,1,0,0] y porTurno=[1,0,2,0] | Correcto ✔ — coincide con lo esperado (0 ms) |
| 18 | Matriz fuera de rango | MatrizCarriles | asignar(6,0), consultar(0,4), liberar(-1,0) | IndexOutOfBoundsException | Correcto ✔ — coincide con lo esperado (1 ms) |
| 19 | Matriz vacia | MatrizCarriles | ocupacionPorDia() en matriz nueva | seis ceros y 0 ocupados | Correcto ✔ — coincide con lo esperado (1 ms) |
| 20 | Insercion al final | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | insertar ids 3, 1, 2 | recorrer() = [3, 1, 2] y tamanio 3 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 21 | Eliminar por id (cabeza, medio, cola) | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | eliminarPorId(3), (2) y luego insertar 9 | [1] y luego [1, 9] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 22 | Eliminar id inexistente | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | eliminarPorId(99) | false y la lista no cambia | Correcto ✔ — coincide con lo esperado (0 ms) |
| 23 | Busqueda secuencial existente | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | buscarPorEstudiante('EST001') y buscarPorId(1) | ids [3, 2] y el registro de EST002 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 24 | Busqueda secuencial inexistente | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | buscarPorEstudiante('EST999') y buscarPorId(77) | arreglo vacio y null | Correcto ✔ — coincide con lo esperado (2 ms) |
| 25 | Ordenar por id (insercion sobre nodos) | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | ids [3, 1, 2] | [1, 2, 3] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 26 | Ordenar por hora | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | horas 10:30, 09:00, 08:15 | ids [2, 1, 3] (08:15, 09:00, 10:30) | Correcto ✔ — coincide con lo esperado (1 ms) |
| 27 | Lista vacia | ListaEnlazadaAsistencias (TAD_GestionAsistencia) | recorrer, ordenar y eliminar en lista nueva | arreglo vacio, sin errores y false | Correcto ✔ — coincide con lo esperado (0 ms) |
| 28 | Insertar al final y recorrer en ambos sentidos | ListaDobleHistorial | insertar ids 1, 2, 3 | adelante [1,2,3] y atras [3,2,1] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 29 | Avanzar con cursor | ListaDobleHistorial | cursor en 1, avanzar() x3 | 2, 3 y el tercer avance devuelve false (sigue en 3) | Correcto ✔ — coincide con lo esperado (1 ms) |
| 30 | Retroceder con cursor | ListaDobleHistorial | irAlFinal() y retroceder() x3 | 2, 1 y el tercer retroceso devuelve false | Correcto ✔ — coincide con lo esperado (0 ms) |
| 31 | Ir al inicio / al final | ListaDobleHistorial | irAlFinal() e irAlInicio() | actual = 3 (pos. 3) y luego 1 (pos. 1) | Correcto ✔ — coincide con lo esperado (1 ms) |
| 32 | Historial vacio | ListaDobleHistorial | actual(), avanzar(), retroceder() en lista nueva | null, false, false y recorridos vacios | Correcto ✔ — coincide con lo esperado (0 ms) |
| 33 | Push y peek | PilaAcciones | push('Registro EST001'), push('Edicion EST002') | peek = 'Edicion EST002' y tamanio 2 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 34 | Orden LIFO con pop | PilaAcciones | push A, B, C y pop x3 | C, B, A y la pila queda vacia | Correcto ✔ — coincide con lo esperado (0 ms) |
| 35 | Pila vacia | PilaAcciones | pop() y peek() sobre pila nueva | IllegalStateException en ambos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 36 | Visualizar y recorrer sin modificar | PilaAcciones | push A, B y visualizar() | 'CIMA → [B] → [A] → FONDO', arreglo [B, A] y tamanio 2 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 37 | Enqueue y frente | ColaRecepcion | enqueue EST001, EST002, EST003 | frente = EST001 y tamanio 3 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 38 | Orden FIFO con dequeue | ColaRecepcion | enqueue A, B, C y dequeue x3 | A, B, C y la cola queda vacia | Correcto ✔ — coincide con lo esperado (0 ms) |
| 39 | Cola vacia | ColaRecepcion | dequeue() y frente() sobre cola nueva | IllegalStateException en ambos | Correcto ✔ — coincide con lo esperado (1 ms) |
| 40 | Recorrer y buscar sin modificar | ColaRecepcion | cola [A, B] y contiene('B') / contiene('Z') | arreglo [A, B], true, false y tamanio 2 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 41 | Prioridad por menor saldo | ColaPrioridadRenovaciones | encolar saldos 3, 0, 2, 1 | desencolar da 0, 1, 2, 3 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 42 | Empate de saldo y crecimiento del arreglo | ColaPrioridadRenovaciones | 20 suscripciones en heap de capacidad 2 (saldos repetidos) | sale ordenado por saldo y luego por id | Correcto ✔ — coincide con lo esperado (1 ms) |
| 43 | Recorrer por prioridad sin vaciar | ColaPrioridadRenovaciones | saldos 2, 1, 3 y recorrerPorPrioridad() | [1, 2, 3] y tamanio sigue en 3 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 44 | Cola de prioridad vacia | ColaPrioridadRenovaciones | desencolar() y frente() sobre cola nueva | IllegalStateException | Correcto ✔ — coincide con lo esperado (0 ms) |
| 45 | Construccion e insercion | ArbolProgramas | arbol Yaku + insertar('Avanzado','Master',IZQUIERDO) | 11 → 12 nodos y altura 4 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 46 | Insercion invalida (binario) | ArbolProgramas | 3er hijo en 'Formativo', padre inexistente, nombre repetido | false en los tres casos | Correcto ✔ — coincide con lo esperado (0 ms) |
| 47 | Busqueda existente e inexistente | ArbolProgramas | buscar('Intermedio') y buscar('Waterpolo') | nodo hoja 'Intermedio' y null | Correcto ✔ — coincide con lo esperado (1 ms) |
| 48 | Recorridos preorden, inorden y postorden | ArbolProgramas | arbol de programas Yaku | orden esperado de cada recorrido | Correcto ✔ — coincide con lo esperado (0 ms) |
| 49 | Eliminar subarbol | ArbolProgramas | eliminar('Formativo') y eliminar('Nada') | quita 7 nodos (quedan 4, altura 3) y 0 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 50 | Arbol vacio | ArbolProgramas | recorridos y altura de un arbol nuevo; luego insertar raiz | arreglos vacios, altura 0; raiz creada | Correcto ✔ — coincide con lo esperado (0 ms) |
| 51 | Posiciones para dibujar | ArbolProgramas | dibujar() del arbol Yaku | 11 posiciones, raiz en nivel 0 con columna = indice inorden 7 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 52 | Insercion y recorrido inorden | ArbolBinarioBusqueda | insertar mendoza, castro, torres, abad, flores, ramos, vargas | inorden alfabetico y tamanio 7 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 53 | Recorridos preorden y postorden | ArbolBinarioBusqueda | mismo arbol | pre [mendoza, castro, abad, flores, torres, ramos, vargas] y post [abad, flores, castro, ramos, vargas, torres, mendoza] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 54 | Busqueda existente e inexistente | ArbolBinarioBusqueda | buscar('flores'), buscar('zapata'), prefijo 'ca' / 'x' | 'flores', null, [castro], [] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 55 | Eliminar nodo con dos hijos | ArbolBinarioBusqueda | eliminar('castro') y eliminar('zapata') | true (inorden sigue ordenado sin castro) y false | Correcto ✔ — coincide con lo esperado (0 ms) |
| 56 | Altura y posiciones de dibujo | ArbolBinarioBusqueda | arbol balanceado de 7 nodos | altura 3 y raiz 'mendoza' en columna 3, nivel 0 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 57 | ABB vacio | ArbolBinarioBusqueda | recorridos, altura y buscar en arbol nuevo | arreglos vacios, altura 0 y null | Correcto ✔ — coincide con lo esperado (1 ms) |
| 58 | Inserciones ascendentes (caso RR) | ArbolAVLSuscripciones | insertar 10,20,30,40,50 | rotaciones simples izquierda en 10 y 30; |FE|<=1; inorden [10..50]; raiz 20 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 59 | Inserciones descendentes (caso LL) | ArbolAVLSuscripciones | insertar 50,40,30 | 'Rotación simple derecha en nodo 50'; raiz 40; |FE|<=1 | Correcto ✔ — coincide con lo esperado (0 ms) |
| 60 | Rotacion doble izquierda-derecha (caso LR) | ArbolAVLSuscripciones | insertar 30,10,20 | una rotacion doble LR en 30; raiz 20; |FE|<=1 | Correcto ✔ — coincide con lo esperado (2 ms) |
| 61 | Rotacion doble derecha-izquierda (caso RL) | ArbolAVLSuscripciones | insertar 10,30,20 | una rotacion doble RL en 10; raiz 20; |FE|<=1 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 62 | Secuencia grande ordenada | ArbolAVLSuscripciones | insertar 1..1000 en orden ascendente | |FE|<=1 en todo nodo y altura <= 1.44·log2(1001) (≈14) | Correcto ✔ — coincide con lo esperado (3 ms) |
| 63 | Eliminacion con rebalanceo | ArbolAVLSuscripciones | arbol 20,10,30,40 y eliminar(10) | 'Rotación simple izquierda en nodo 20'; inorden [20,30,40]; |FE|<=1 | Correcto ✔ — coincide con lo esperado (1 ms) |
| 64 | Eliminacion de nodo con dos hijos e inexistente | ArbolAVLSuscripciones | 1..15 y eliminar 8 (raiz), 4, 12 y 99 | true x3, false; |FE|<=1 tras cada paso | Correcto ✔ — coincide con lo esperado (0 ms) |
| 65 | Busqueda existente e inexistente | ArbolAVLSuscripciones | buscar(30) y buscar(35) en 10..50 | suscripcion de EST30 y null | Correcto ✔ — coincide con lo esperado (1 ms) |
| 66 | Recorridos inorden, preorden, postorden y valores | ArbolAVLSuscripciones | 10..50 | in [10,20,30,40,50], post [10,30,50,40,20], valores por id | Correcto ✔ — coincide con lo esperado (2 ms) |
| 67 | AVL vacio | ArbolAVLSuscripciones | altura, recorridos, buscar y eliminar en arbol nuevo | 0, arreglos vacios, null y false | Correcto ✔ — coincide con lo esperado (1 ms) |
| 68 | Insertar vertices y aristas | GrafoDirigido | aristas A→B, A→C, B→D, C→D (+A→B repetida) y vertice E | 5 vertices y 4 aristas (sin duplicar) | Correcto ✔ — coincide con lo esperado (1 ms) |
| 69 | Buscar arista existente e inexistente | GrafoDirigido | existeArista(A,B), (B,A), (X,A) | true, false, false | Correcto ✔ — coincide con lo esperado (0 ms) |
| 70 | Recorrido BFS con cola propia | GrafoDirigido | alcanzablesDesde('A') y desde 'E' | [B, C, D] y [] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 71 | Maquina de estados de suscripcion | GrafoDirigido | grafo ACTIVA/AGOTADA/CANCELADA y BFS desde CANCELADA | CANCELADA→ACTIVA permitido, CANCELADA→AGOTADA no; alcanza [ACTIVA, AGOTADA] | Correcto ✔ — coincide con lo esperado (1 ms) |
| 72 | CRUD de estudiantes (JDBC) | Repositorios JDBC y servicios sobre H2 en memoria | guardar 2, actualizar EST002, buscar EST999, eliminar EST001 | datos persistidos, null, ultimo id EST002 | Correcto ✔ — coincide con lo esperado (4 ms) |
| 73 | Suscripciones y asistencias (JDBC) | Repositorios JDBC y servicios sobre H2 en memoria | guardar suscripcion y 3 asistencias de EST001 | id generado, listarPorFecha por id, listarPorEstudiante por fecha/hora, contar = 3 | Correcto ✔ — coincide con lo esperado (142 ms) |
| 74 | Tabla carriles (PK y FK) | Repositorios JDBC y servicios sobre H2 en memoria | reservar (0,0) dos veces y para EST999 | la 2.a reserva y la de alumno inexistente lanzan RepositorioException | Correcto ✔ — coincide con lo esperado (7 ms) |
| 75 | Bug FK al eliminar estudiante | Repositorios JDBC y servicios sobre H2 en memoria | eliminar alumno con suscripcion CANCELADA / con asistencias / con carril / sin nada | TIENE_REGISTROS_ASOCIADOS x3 (sin excepcion) y ELIMINADO | Correcto ✔ — coincide con lo esperado (7 ms) |
| 76 | Deshacer con PilaAcciones | Repositorios JDBC y servicios sobre H2 en memoria | eliminar EST002 y deshacer; registrar EST003 con suscripcion y deshacer | EST002 restaurado; el 2.o deshacer falla y la accion sigue en la pila | Correcto ✔ — coincide con lo esperado (18 ms) |
| 77 | Servicios con estructuras (AVL, colas, listas, matriz) | Repositorios JDBC y servicios sobre H2 en memoria | abonar, cancelar, llegada + atencion en recepcion, reservar carril | AVL sincronizado, clase descontada, lista del dia e historial con 1 registro, matriz recargada | Correcto ✔ — coincide con lo esperado (7 ms) |

**Total: 77 casos, 77 correctos, 0 fallidos.**

## 6. Notas para la sustentación

- **Regla del curso**: en `com.yaku.estructuras` no hay ninguna importación de `java.util` salvo
  `java.util.function` (interfaces funcionales `Function`, `IntFunction` y `Predicate`, que el enunciado
  permite para crear los arreglos `T[]`). Los recorridos devuelven arreglos propios.
- **Bug corregido**: eliminar un alumno con suscripción AGOTADA o CANCELADA, con asistencias o con carriles
  fallaba por clave foránea. Ahora `EstudianteService.eliminar` devuelve `TIENE_REGISTROS_ASOCIADOS` y la
  interfaz muestra qué registros lo impiden. El deshacer consulta la cima (`peek`), revierte y solo entonces
  desapila (`pop`), así que una reversión imposible no pierde la acción.
- **Datos en memoria**: el catálogo de paquetes, la fila de recepción y el árbol de programas viven en los
  servicios durante la sesión (no tienen tabla en la base de datos); los carriles sí se persisten.
- **Datos de demostración**: `mvn -q compile exec:java@seed` (borra y recarga la base local).
- **Ejecución**: GUI con `mvn javafx:run`; consola con `mvn exec:java`; el jar abre la GUI (`com.yaku.Launcher`).
  JavaFX 24 requiere un JDK 22 o superior para ejecutar la interfaz gráfica.
