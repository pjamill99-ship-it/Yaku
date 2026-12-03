-- Esquema de la base de datos embebida H2 (se crea al iniciar la aplicacion).

CREATE TABLE IF NOT EXISTS estudiantes (
    id VARCHAR(10) PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    telefono VARCHAR(15)
);

CREATE TABLE IF NOT EXISTS suscripciones (
    id INT AUTO_INCREMENT PRIMARY KEY,
    estudiante_id VARCHAR(10) NOT NULL UNIQUE,
    clases_restantes INT NOT NULL,
    fecha_inicio DATE NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVA',
    FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id)
);

CREATE TABLE IF NOT EXISTS asistencias (
    id INT AUTO_INCREMENT PRIMARY KEY,
    estudiante_id VARCHAR(10) NOT NULL,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id)
);

-- La matriz de carriles fue reemplazada por los horarios de cada alumno.
DROP TABLE IF EXISTS carriles;

-- Turnos semanales de cada alumno. La matriz MatrizHorarios (6 dias x 4
-- turnos, 6 cupos por celda) se recalcula sumando un cupo por cada fila.
CREATE TABLE IF NOT EXISTS horarios (
    estudiante_id VARCHAR(10) NOT NULL,
    dia INT NOT NULL,
    turno INT NOT NULL,
    PRIMARY KEY (estudiante_id, dia, turno),
    FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id),
    CHECK (dia BETWEEN 0 AND 5),
    CHECK (turno BETWEEN 0 AND 3)
);

-- Catalogo de paquetes de clases. Se carga al iniciar en el arreglo
-- CatalogoPaquetes (capacidad fija 10) y el orden de las filas (id) es el
-- orden de las posiciones del arreglo.
CREATE TABLE IF NOT EXISTS paquetes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL UNIQUE,
    clases INT NOT NULL,
    precio DECIMAL(10, 2) NOT NULL,
    CHECK (clases > 0),
    CHECK (precio >= 0)
);
