# BiblioTech

Sistema de escritorio en Java para registrar materiales y usuarios, prestar ejemplares, calcular multas y consultar el historial. El Sprint 4 utiliza MySQL y JDBC. El controlador Connector/J está incluido en `lib`.

## Actualizar la instalación local

1. Cierra BiblioTech. En Workbench abre la conexión local como administrador de MySQL y selecciona la base existente `bibliotech`.
2. Ejecuta por separado, con el primer rayo, `cuentas.sql`, `solicitudes.sql` y `administracion.sql` desde esta carpeta. Conserva la contraseña de `bt_admin` si ya existe. Para una base nueva, créala y ejecuta primero `bibliotech.sql`.
3. Abre `iniciar.bat` desde `PROYECTO_DSOO` y entra con `ADMIN`. Los préstamos, solicitudes y cuentas existentes se mantienen en la misma base. Los datos de muestra se agregan una sola vez.
4. Si quieres generar un respaldo actualizado en esta carpeta, ingresa como bibliotecario y pulsa **Respaldar DAT**.

## Ejecutar en Windows

1. En la laptop instala el JDK 21. El equipo usa una base MySQL 8 compartida en la nube.
2. En el panel de tu proveedor crea la base y una cuenta de aplicación. Desde MySQL Workbench conéctate a esa base y ejecuta [bibliotech.sql](bibliotech.sql) una sola vez para crear las tablas. La aplicación necesita permisos de lectura, inserción y actualización. Si el proveedor restringe las conexiones, habilita la dirección de tu laptop.
3. Copia `conexion.ejemplo.properties` como `conexion.properties`. En la URL coloca el host, puerto y nombre de base del proveedor. Para abrir la ventana solo necesitas la URL. Cada persona ingresa su código y contraseña en la pantalla de acceso. Los campos usuario y clave solo se usan en la prueba técnica con una base separada. Conserva la verificación TLS y configura el certificado del proveedor si lo requiere. Git excluye este archivo.
4. Si vas a recuperar el Sprint 3, coloca tu `bibliotech.dat` en la misma carpeta que `iniciar.bat` **antes del primer inicio**. La primera ejecución importa el archivo en la base recién preparada. Si falta el DAT, el programa carga El Aleph, Ciencia Hoy, Ana Flores y Luis Soto. La marca en la tabla `conversion` evita repetir la importación. Un error al importar revierte todos los registros importados y permite reintentar con el archivo corregido. Cada tipo de registro necesita un código único.
5. Configura las cuentas como se indica a continuación y abre `iniciar.bat`. Cada registro, préstamo, devolución o pago se guarda primero en MySQL. Después, la ventana descarga los datos actualizados y guarda el respaldo bibliotech.dat en esta laptop. Si el respaldo falla, usa Respaldar DAT para reintentarlo.

## Inicio de sesión

En Workbench, como administrador, ejecuta primero `bibliotech.sql` sobre la base bibliotech y después `cuentas.sql` y `solicitudes.sql`. Este último crea los dos roles y las vistas que limitan cada alumno a sus propios registros.

Para la demostración local en MySQL 8.0.18 o posterior, abre `cuentas_locales.sql`. Ejecuta cada CREATE USER por separado y guarda la contraseña aleatoria que Workbench muestra para esa persona. Ejecuta también sus dos sentencias GRANT y SET DEFAULT ROLE. En la nube, el administrador debe adaptar el host de las cuentas a la conexión autorizada por el proveedor.

Abre la aplicación. Ingresa primero como **Bibliotecario**, código **B001**, con su contraseña. Esto permite inicializar los registros de ejemplo si la base es nueva. Cierra la ventana y vuelve a abrirla como **Alumno**, código **A001**, con la otra contraseña. El alumno puede consultar el catálogo, sus préstamos y su deuda, y enviar solicitudes al bibliotecario. El bibliotecario registra operaciones, genera reportes y guarda el respaldo local.

Para otra persona, registra su ficha y crea su cuenta MySQL con el mismo patrón y el rol correspondiente. Por ejemplo, A002 usa la cuenta alu_A002. En la ventana se escribe solo A002. Si migraste datos propios, utiliza códigos existentes. Distribuye a los alumnos únicamente el programa y la URL de la base. Conserva los respaldos DAT, reportes completos y credenciales de administración en la laptop del bibliotecario.

## Solicitudes de préstamo

Si ya tienes las dos cuentas funcionando, abre y ejecuta solo `solicitudes.sql` en MySQL Workbench con el administrador, sobre la misma base bibliotech. Las cuentas existentes conservan su contraseña.

Como alumno, selecciona un material disponible en **Catálogo** y pulsa **Solicitar préstamo**. Revisa el resultado en **Mis solicitudes** con **Actualizar**. Como bibliotecario, abre **Solicitudes**, selecciona una fila y pulsa **Aprobar** o **Rechazar**. Al aprobar, se registra el préstamo y se descuenta un ejemplar en la misma transacción. Si falta stock o hay una multa pendiente, la solicitud sigue pendiente para que el bibliotecario decida qué hacer.

## Cuentas desde la ventana

En Workbench, con el administrador de MySQL, ejecuta todo `administracion.sql`. Si ya existe `bt_admin`, conserva su contraseña. Si es nuevo, guarda la contraseña que aparezca en el resultado de CREATE USER. Esta configuración de altas usa cuentas locales.

- **Superadministrador.** Entra con el código `ADMIN` y la contraseña de `bt_admin`. Consulta **Bibliotecarios**, **Alumnos**, **Materiales** y **Préstamos**. En **Añadir bibliotecario**, escribe el nombre y el correo. El ID es interno y el código se asigna en secuencia (B001, B002 y así sucesivamente). Para emitir una clave a un bibliotecario registrado, selecciona su ficha y pulsa **Generar clave de bibliotecario**.
- **Bibliotecario.** Entra con su código y contraseña. Solo un bibliotecario activo puede generar o restablecer la clave de un alumno. Al registrar una ficha se muestran el código asignado y la clave temporal, ambos con opción de copiar. Para una ficha existente, usa **Generar clave de alumno** en la barra superior. Entrega la clave temporal al alumno en privado.
- **Alumno.** Entra con el código asignado y su clave temporal. En su pantalla, pulsa **Cambiar contraseña**, escribe la temporal y confirma una nueva de exactamente ocho dígitos. Con eso se habilitan sus consultas. Puede usar el mismo botón para cambiarla posteriormente.

Los códigos y contraseñas ya configurados siguen funcionando, sin seleccionar el perfil. Usa códigos distintos para alumnos y bibliotecarios y reserva `ADMIN` para el superadministrador.

Si ya tienes una instalación, vuelve a ejecutar `cuentas.sql` para actualizar las consultas del alumno. Al ingresar como ADMIN por primera vez con esta versión, se añaden dos alumnos, un bibliotecario, un libro y una revista de muestra. Las fichas de muestra se crean sin cuentas de acceso.

## Uso de la ventana

- **Registrar Material**. El código se asigna automáticamente según el tipo (L para libros y R para revistas). Para un libro, ingresa título, autor, ISBN y ejemplares disponibles. Para una revista, ingresa título, número, mes y año. Cada revista se registra como una unidad.
- **Registrar**. El bibliotecario ingresa nombre, correo y carrera del alumno. La ventana muestra el código asignado y la clave temporal al guardar.
- **Solicitudes**. Aprueba o rechaza las solicitudes de los alumnos. Al aprobar se crea el préstamo por siete días para libros o tres para revistas.
- **Ajustar ejemplares**. Selecciona un libro del catálogo y usa **+1 ejemplar** o **−1 ejemplar**. Se ajustan los ejemplares disponibles.
- **Devolver**. Ingresa los códigos del alumno y del material. El sistema muestra los días de retraso del préstamo activo y calcula la multa al registrar la devolución.
- **Pagar Multa**. Escribe el código del alumno en la sección Pago de multas. El pago cancela su deuda total.
- **Mi deuda**. El alumno puede ver qué materiales originaron las multas y el saldo total por pagar. Después de un pago, el saldo baja a cero y la tabla conserva las multas originales como historial.
- **Catálogo, Alumnos y Préstamos**. Cada botón consulta la base. **Exportar TXT** crea el reporte y **Respaldar DAT** guarda una copia que puede importarse en una base nueva.

- **Exportar reporte TXT**. Desde ADMIN, elige dónde guardar el reporte general de bibliotecarios, alumnos, materiales y préstamos.


## Eliminar fichas

ADMIN puede eliminar bibliotecarios y alumnos desde sus tablas. El bibliotecario puede eliminar alumnos desde Alumnos. Selecciona la fila y confirma. Se elimina la ficha y su cuenta local, si existe. Se conservan los alumnos con deuda, préstamos o solicitudes para mantener el historial. Para habilitar estos botones sobre una instalación anterior, ejecuta completo administracion.sql en Workbench.
