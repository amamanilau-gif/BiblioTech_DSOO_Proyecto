USE bibliotech;
-- Ejecutar una sola vez en el servidor local con una cuenta administradora.
-- Cada CREATE USER devuelve la contraseña generada en una fila de resultados.
CREATE USER 'bib_B001'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT 'gestor_bibliotech' TO 'bib_B001'@'localhost';
SET DEFAULT ROLE 'gestor_bibliotech' TO 'bib_B001'@'localhost';

CREATE USER 'alu_A001'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT 'lector_bibliotech' TO 'alu_A001'@'localhost';
SET DEFAULT ROLE 'lector_bibliotech' TO 'alu_A001'@'localhost';
