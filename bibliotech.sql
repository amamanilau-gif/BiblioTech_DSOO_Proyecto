CREATE TABLE IF NOT EXISTS materiales (
    codigo VARCHAR(100) PRIMARY KEY CHECK(trim(codigo) <> ''),
    titulo TEXT NOT NULL,
    tipo VARCHAR(10) NOT NULL CHECK(tipo IN ('Libro','Revista')),
    disponibles INTEGER NOT NULL,
    autor TEXT, isbn TEXT, numero INTEGER, mes TEXT, anio INTEGER,
    CHECK(disponibles >= 0 AND (tipo = 'Libro' OR disponibles <= 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;
CREATE TABLE IF NOT EXISTS alumnos (
    codigo VARCHAR(100) PRIMARY KEY CHECK(trim(codigo) <> ''),
    id INTEGER NOT NULL, nombre TEXT NOT NULL, correo TEXT NOT NULL, carrera TEXT NOT NULL,
    deuda DOUBLE NOT NULL CHECK(deuda >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;
CREATE TABLE IF NOT EXISTS bibliotecarios (
    codigo VARCHAR(100) PRIMARY KEY CHECK(trim(codigo) <> ''),
    id INTEGER NOT NULL, nombre TEXT NOT NULL, correo TEXT NOT NULL, turno TEXT NOT NULL,
    activo INTEGER NOT NULL CHECK(activo IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;
CREATE TABLE IF NOT EXISTS prestamos (
    id INTEGER AUTO_INCREMENT PRIMARY KEY,
    alumno VARCHAR(100) NOT NULL,
    material VARCHAR(100) NOT NULL,
    inicio DATE NOT NULL, limite DATE NOT NULL, devolucion DATE,
    multa DOUBLE NOT NULL CHECK(multa >= 0),
    FOREIGN KEY (alumno) REFERENCES alumnos(codigo),
    FOREIGN KEY (material) REFERENCES materiales(codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE IF NOT EXISTS conversion (version INT PRIMARY KEY) ENGINE=InnoDB;
