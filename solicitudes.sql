USE bibliotech;

CREATE TABLE IF NOT EXISTS solicitudes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    alumno VARCHAR(100) NOT NULL,
    material VARCHAR(100) NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(12) NOT NULL DEFAULT 'Pendiente',
    pendiente INT GENERATED ALWAYS AS (CASE WHEN estado = 'Pendiente' THEN 1 END) STORED,
    UNIQUE (alumno, material, pendiente),
    CHECK (estado IN ('Pendiente', 'Aprobada', 'Rechazada')),
    FOREIGN KEY (alumno) REFERENCES alumnos(codigo),
    FOREIGN KEY (material) REFERENCES materiales(codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE OR REPLACE SQL SECURITY DEFINER VIEW mis_solicitudes AS
SELECT id, alumno, material, fecha, estado FROM solicitudes
WHERE CONCAT('alu_', alumno) = SUBSTRING_INDEX(USER(), '@', 1)
WITH CASCADED CHECK OPTION;

GRANT SELECT ON bibliotech.mis_solicitudes TO 'lector_bibliotech';

DROP PROCEDURE IF EXISTS solicitar_material;
DELIMITER $$
CREATE PROCEDURE solicitar_material(IN codigo_material VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci)
SQL SECURITY DEFINER
BEGIN
    INSERT INTO solicitudes(alumno, material)
    SELECT a.codigo, m.codigo FROM alumnos a CROSS JOIN materiales m
    WHERE BINARY CONCAT('alu_', a.codigo) = BINARY SUBSTRING_INDEX(USER(), '@', 1)
      AND m.codigo = codigo_material AND m.disponibles > 0;
    IF ROW_COUNT() = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El material ya no está disponible o falta tu ficha.';
    END IF;
END$$
DELIMITER ;
GRANT EXECUTE ON PROCEDURE bibliotech.solicitar_material TO 'lector_bibliotech';
