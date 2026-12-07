USE bibliotech;

CREATE OR REPLACE SQL SECURITY DEFINER VIEW mi_ficha AS
SELECT codigo, nombre, deuda FROM alumnos
WHERE CONCAT('alu_', codigo) = SUBSTRING_INDEX(USER(), '@', 1);

CREATE OR REPLACE SQL SECURITY DEFINER VIEW mis_prestamos AS
SELECT p.id, p.material AS codigo_material, m.titulo, p.limite, p.devolucion, p.multa
FROM prestamos p JOIN materiales m ON m.codigo = p.material
WHERE CONCAT('alu_', p.alumno) = SUBSTRING_INDEX(USER(), '@', 1);

CREATE ROLE IF NOT EXISTS 'lector_bibliotech', 'gestor_bibliotech';
GRANT SELECT ON bibliotech.materiales TO 'lector_bibliotech';
GRANT SELECT ON bibliotech.mi_ficha TO 'lector_bibliotech';
GRANT SELECT ON bibliotech.mis_prestamos TO 'lector_bibliotech';
GRANT SELECT, INSERT, UPDATE ON bibliotech.* TO 'gestor_bibliotech';
