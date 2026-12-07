USE bibliotech;

DROP PROCEDURE IF EXISTS alta_cuenta;
DELIMITER $$
CREATE PROCEDURE alta_cuenta(IN perfil VARCHAR(20), IN codigo_persona VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci, IN clave_temporal VARCHAR(40))
SQL SECURITY DEFINER
BEGIN
    DECLARE cuenta VARCHAR(64);
    DECLARE rol VARCHAR(32);
    DECLARE usuario VARCHAR(32);
    DECLARE creada BOOLEAN DEFAULT FALSE;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        IF creada THEN
            SET @alta_sql = CONCAT('DROP USER ', cuenta);
            PREPARE limpieza FROM @alta_sql;
            EXECUTE limpieza;
            DEALLOCATE PREPARE limpieza;
        END IF;
        SET @alta_sql = NULL;
        RESIGNAL;
    END;
    SET usuario = SUBSTRING_INDEX(USER(), '@', 1);
    IF perfil IS NULL OR NOT (
        (perfil = 'Bibliotecario' AND CAST(usuario AS BINARY) = CAST('bt_admin' AS BINARY))
        OR (perfil = 'Alumno' AND EXISTS (
            SELECT 1 FROM bibliotecarios
            WHERE CAST(CONCAT('bib_', codigo) AS BINARY) = CAST(usuario AS BINARY) AND activo = 1
        ))
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No tienes permiso para crear esta cuenta.';
    END IF;
    IF codigo_persona IS NULL OR NOT REGEXP_LIKE(codigo_persona, '^[A-Za-z0-9_-]{1,28}$', 'c')
       OR UPPER(codigo_persona) = 'ADMIN'
       OR clave_temporal IS NULL OR NOT REGEXP_LIKE(clave_temporal, '^[A-Za-z0-9_!.-]{20,40}$', 'c') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Código o contraseña temporal inválida.';
    END IF;
    IF perfil = 'Alumno' AND EXISTS (SELECT 1 FROM alumnos WHERE codigo = codigo_persona) THEN
        SET cuenta = CONCAT(QUOTE(CONCAT('alu_', (SELECT codigo FROM alumnos WHERE codigo = codigo_persona))), '@localhost');
        SET rol = 'lector_bibliotech';
    ELSEIF perfil = 'Bibliotecario' AND EXISTS (SELECT 1 FROM bibliotecarios WHERE codigo = codigo_persona AND activo = 1) THEN
        SET cuenta = CONCAT(QUOTE(CONCAT('bib_', (SELECT codigo FROM bibliotecarios WHERE codigo = codigo_persona))), '@localhost');
        SET rol = 'gestor_bibliotech';
    ELSE
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Registra primero la ficha con ese código.';
    END IF;

    BEGIN
        DECLARE CONTINUE HANDLER FOR 1396 SET creada = FALSE;
        SET @alta_sql = CONCAT('CREATE USER ', cuenta, ' IDENTIFIED BY ', QUOTE(clave_temporal),
                               IF(perfil = 'Alumno', ' PASSWORD EXPIRE', ''));
        PREPARE alta FROM @alta_sql;
        SET creada = TRUE;
        EXECUTE alta;
        DEALLOCATE PREPARE alta;
    END;
    IF NOT creada THEN
        SET @alta_sql = CONCAT('ALTER USER ', cuenta, ' IDENTIFIED BY ', QUOTE(clave_temporal),
                               IF(perfil = 'Alumno', ' PASSWORD EXPIRE', ''));
        PREPARE alta FROM @alta_sql;
        EXECUTE alta;
        DEALLOCATE PREPARE alta;
    END IF;

    SET @alta_sql = CONCAT('GRANT ', QUOTE(rol), ' TO ', cuenta);
    PREPARE alta FROM @alta_sql;
    EXECUTE alta;
    DEALLOCATE PREPARE alta;

    SET @alta_sql = CONCAT('ALTER USER ', cuenta, ' DEFAULT ROLE ', QUOTE(rol));
    PREPARE alta FROM @alta_sql;
    EXECUTE alta;
    DEALLOCATE PREPARE alta;
    SET @alta_sql = NULL;
END$$
DELIMITER ;

CREATE USER IF NOT EXISTS 'bt_admin'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT 'gestor_bibliotech' TO 'bt_admin'@'localhost';
SET DEFAULT ROLE 'gestor_bibliotech' TO 'bt_admin'@'localhost';
GRANT EXECUTE ON PROCEDURE bibliotech.alta_cuenta TO 'gestor_bibliotech';

GRANT DELETE ON bibliotech.materiales TO 'gestor_bibliotech';

DROP PROCEDURE IF EXISTS eliminar_persona;
DELIMITER $$
CREATE PROCEDURE eliminar_persona(IN perfil VARCHAR(20), IN codigo_persona VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci)
SQL SECURITY DEFINER
BEGIN
    DECLARE usuario VARCHAR(32);
    DECLARE codigo_real VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci;
    DECLARE cuenta VARCHAR(110);
    SET usuario = SUBSTRING_INDEX(USER(), '@', 1);
    IF CAST(usuario AS BINARY) <> CAST('bt_admin' AS BINARY) AND NOT (perfil = 'Alumno' AND EXISTS (
        SELECT 1 FROM bibliotecarios WHERE CAST(CONCAT('bib_', codigo) AS BINARY) = CAST(usuario AS BINARY) AND activo = 1
    )) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No tienes permiso para eliminar esta ficha.';
    END IF;

    IF codigo_persona IS NULL OR NOT REGEXP_LIKE(codigo_persona, '^[A-Za-z0-9_-]{1,28}$', 'c') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Código inválido.';
    END IF;
    IF perfil = 'Alumno' THEN
        SET codigo_real = (SELECT codigo FROM alumnos WHERE codigo = codigo_persona);
        DELETE FROM alumnos WHERE codigo = codigo_real AND deuda = 0
          AND NOT EXISTS (SELECT 1 FROM prestamos WHERE alumno = codigo_real)
          AND NOT EXISTS (SELECT 1 FROM solicitudes WHERE alumno = codigo_real);
        IF ROW_COUNT() = 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El alumno no existe o tiene deuda, préstamos o solicitudes registrados.';
        END IF;
        SET cuenta = CONCAT('alu_', codigo_real);
    ELSEIF perfil = 'Bibliotecario' THEN
        SET codigo_real = (SELECT codigo FROM bibliotecarios WHERE codigo = codigo_persona);
        IF codigo_real IS NULL THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El bibliotecario ya no existe.';
        END IF;
        SET cuenta = CONCAT('bib_', codigo_real);
    ELSE
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Perfil inválido.';
    END IF;

    SET @baja_sql = CONCAT('DROP USER IF EXISTS ', QUOTE(cuenta), '@localhost');
    PREPARE baja FROM @baja_sql;
    EXECUTE baja;
    DEALLOCATE PREPARE baja;
    SET @baja_sql = NULL;
    IF perfil = 'Bibliotecario' THEN
        DELETE FROM bibliotecarios WHERE codigo = codigo_real;
    END IF;
END$$
DELIMITER ;
GRANT EXECUTE ON PROCEDURE bibliotech.eliminar_persona TO 'gestor_bibliotech';
