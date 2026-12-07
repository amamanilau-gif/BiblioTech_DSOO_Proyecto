package arch;

import java.io.*;
import java.sql.*;
import java.util.Properties;
import java.time.LocalDate;

public class BaseDatos {
    private final Properties config = new Properties();

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(config.getProperty("url"), config.getProperty("usuario"), config.getProperty("clave"));
    }

    public void iniciar() throws SQLException, IOException, ClassNotFoundException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Reader lector = new InputStreamReader(new FileInputStream(GestorArchivos.archivoLocal("conexion.properties")), "UTF-8")) {
            config.load(lector);
        }
        cargarDatosIniciales();
    }

    private void configurarCuenta(String usuario, String clave) throws IOException {
        try (Reader lector = new InputStreamReader(new FileInputStream(GestorArchivos.archivoLocal("conexion.properties")), "UTF-8")) {
            config.load(lector);
        }
        config.setProperty("usuario", usuario);
        config.setProperty("clave", clave);
    }

    public enum Perfil { ALUMNO, ALUMNO_PENDIENTE, BIBLIOTECARIO, ADMIN }

    public Perfil entrar(String codigo, String clave) throws Exception {
        if ("ADMIN".equalsIgnoreCase(codigo)) {
            identificarAdmin(clave);
            return Perfil.ADMIN;
        }
        try {
            identificar(codigo, clave, true);
            return Perfil.ALUMNO;
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1820 || ex.getErrorCode() == 1862) {
                // Verifica la clave temporal con MySQL antes de mostrar el cambio de contraseña.
                try (Connection c = conectarAlumno("alu_" + codigo, clave)) {
                    return Perfil.ALUMNO_PENDIENTE;
                }
            }
            if (ex.getErrorCode() != 1045 && ex.getErrorCode() != 1698) throw ex;
        }
        identificar(codigo, clave, false);
        return Perfil.BIBLIOTECARIO;
    }

    public void identificarAdmin(String clave) throws IOException, SQLException {
        configurarCuenta("bt_admin", clave);
        try (Connection c = conectar(); Statement s = c.createStatement()) {
            s.executeQuery("SELECT codigo FROM bibliotecarios LIMIT 1").close();
        }
        cargarDatosIniciales();
        instalarDatosDeMuestra();
    }

    public String altaCuenta(String perfil, String codigo) throws SQLException {
        byte[] aleatorio = new byte[18];
        new java.security.SecureRandom().nextBytes(aleatorio);
        String temporal = "Bt9!" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement("CALL alta_cuenta(?,?,?)")) {
            p.setString(1, perfil);
            p.setString(2, codigo);
            p.setString(3, temporal);
            p.execute();
        }
        return temporal;
    }

    private Connection conectarAlumno(String usuario, String clave) throws SQLException {
        Properties opciones = new Properties();
        opciones.setProperty("user", usuario);
        opciones.setProperty("password", clave);
        opciones.setProperty("disconnectOnExpiredPasswords", "false");
        opciones.setProperty("useServerPrepStmts", "false");
        return DriverManager.getConnection(config.getProperty("url"), opciones);
    }

    public void cambiarClaveAlumno(String actual, String nueva) throws SQLException {
        if (!nueva.matches("[0-9]{8}")) throw new SQLException("La nueva contraseña debe tener exactamente 8 dígitos.");
        String usuario = config.getProperty("usuario", "");
        if (!usuario.startsWith("alu_")) throw new SQLException("Esta opción es para alumnos.");
        try (Connection c = conectarAlumno(usuario, actual);
             PreparedStatement p = c.prepareStatement("ALTER USER USER() IDENTIFIED BY ?")) {
            p.setString(1, nueva);
            p.executeUpdate();
        }
        config.setProperty("clave", nueva);
    }

    public void identificar(String codigo, String clave, boolean alumno) throws Exception {
        configurarCuenta((alumno ? "alu_" : "bib_") + codigo, clave);
        if (!alumno) cargarDatosIniciales();
        String sql = alumno ? "SELECT codigo FROM mi_ficha WHERE codigo=?"
                : "SELECT codigo FROM bibliotecarios WHERE codigo=? AND activo=1";
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, codigo);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new SQLException("La cuenta no tiene una ficha activa.");
            }
        }
    }

    private void instalarDatosDeMuestra() throws SQLException {
        String[] registros = {
            "INSERT INTO alumnos(codigo,id,nombre,correo,carrera,deuda) "
                + "SELECT 'A-DEMO1',COALESCE(MAX(id),0)+1,'Lucía Ramos (demo)','lucia@example.com','Ingeniería de Sistemas',0 FROM alumnos",
            "INSERT INTO alumnos(codigo,id,nombre,correo,carrera,deuda) "
                + "SELECT 'A-DEMO2',COALESCE(MAX(id),0)+1,'Diego Torres (demo)','diego@example.com','Historia',0 FROM alumnos",
            "INSERT INTO bibliotecarios(codigo,id,nombre,correo,turno,activo) "
                + "SELECT 'B-DEMO1',COALESCE(MAX(id),0)+1,'Mariana Vega (demo)','mariana@example.com','',1 FROM bibliotecarios",
            "INSERT INTO materiales(codigo,titulo,tipo,disponibles,autor,isbn) "
                + "VALUES('L-DEMO1','Tradiciones peruanas','Libro',3,'Ricardo Palma','')",
            "INSERT INTO materiales(codigo,titulo,tipo,disponibles,numero,mes,anio) "
                + "VALUES('R-DEMO1','Panorama Cultural (demo)','Revista',1,1,'Julio',2026)"
        };
        try (Connection c = conectar(); Statement sentencia = c.createStatement()) {
            c.setAutoCommit(false);
            try {
                if (sentencia.executeUpdate("INSERT IGNORE INTO conversion(version) VALUES(2)") == 0) {
                    c.commit();
                    return;
                }
                for (String sql : registros) {
                    try {
                        sentencia.executeUpdate(sql);
                    } catch (SQLIntegrityConstraintViolationException ex) {
                        if (ex.getErrorCode() != 1062) throw ex;
                    }
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public Object[][] consultaAdmin(int vista) throws SQLException {
        String[] consultas = {
            "SELECT codigo,nombre,correo,IF(activo=1,'Habilitada','Deshabilitada') FROM bibliotecarios ORDER BY codigo",
            "SELECT codigo,nombre,carrera,deuda,IF(deuda>0,'Por pagar','Sin deuda') FROM alumnos ORDER BY nombre",
            "SELECT codigo,titulo,tipo,disponibles,IF(disponibles>0,'Disponible','No disponible') FROM materiales ORDER BY titulo",
            "SELECT p.id,a.codigo,a.nombre,m.codigo,m.titulo,p.inicio,p.limite,p.devolucion,p.multa,"
                + "CASE WHEN p.devolucion IS NOT NULL THEN 'Devuelto' WHEN p.limite<CURRENT_DATE THEN 'Vencido' "
                + "ELSE 'Activo' END FROM prestamos p JOIN alumnos a ON a.codigo=p.alumno "
                + "JOIN materiales m ON m.codigo=p.material ORDER BY p.id DESC"
        };
        return consultarFilas(consultas[vista]);
    }

    private int[] siguienteBibliotecario(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(id),0)+1, COALESCE(MAX(CASE WHEN codigo REGEXP '^B[0-9]{1,9}$' "
                   + "THEN CAST(SUBSTRING(codigo,2) AS UNSIGNED) END),0)+1 FROM bibliotecarios";
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return new int[]{r.getInt(1), r.getInt(2)};
        }
    }

    public String siguienteCodigoBibliotecario() throws SQLException {
        try (Connection c = conectar()) {
            return String.format(java.util.Locale.ROOT, "B%03d", siguienteBibliotecario(c)[1]);
        }
    }

    public String registrarBibliotecario(String nombre, String correo) throws SQLException {
        try (Connection c = conectar()) {
            for (int intento = 0; intento < 5; intento++) {
                int[] siguiente = siguienteBibliotecario(c);
                String codigo = String.format(java.util.Locale.ROOT, "B%03d", siguiente[1]);
                try {
                    insertar(c, new Bibliotecario(siguiente[0], nombre, correo, "", codigo));
                    return codigo;
                } catch (SQLIntegrityConstraintViolationException ex) {
                    if (ex.getErrorCode() != 1062 || intento == 4) throw ex;
                }
            }
        }
        throw new SQLException("Intenta registrar al bibliotecario de nuevo.");
    }

    public Object[][] consultaAlumno(int vista) throws SQLException {
        String[] consultas = {
            "SELECT codigo,titulo,tipo,disponibles,IF(disponibles>0,'Disponible','No disponible') FROM materiales ORDER BY titulo",
            "SELECT codigo_material,titulo,limite,devolucion,multa,CASE WHEN devolucion IS NOT NULL THEN 'Devuelto' "
                + "WHEN limite<CURRENT_DATE THEN 'Vencido' ELSE 'Activo' END FROM mis_prestamos ORDER BY id DESC",
            "SELECT codigo_material,titulo,devolucion,multa,'Registrada' FROM mis_prestamos WHERE multa>0 ORDER BY devolucion DESC,id DESC",
            "SELECT s.material,m.titulo,s.fecha,s.estado FROM mis_solicitudes s JOIN materiales m ON s.material=m.codigo ORDER BY s.id DESC"
        };
        return consultarFilas(consultas[vista]);
    }

    public double saldoAlumno() throws SQLException {
        try (Connection c = conectar(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT deuda FROM mi_ficha")) {
            if (!r.next()) throw new SQLException("No se encontró la ficha del alumno.");
            return r.getDouble("deuda");
        }
    }

    public Object[][] solicitudesPendientes() throws SQLException {
        return consultarFilas("SELECT s.id,s.alumno,m.titulo,s.fecha,s.estado FROM solicitudes s "
                + "JOIN materiales m ON s.material=m.codigo WHERE s.estado='Pendiente' ORDER BY s.id");
    }

    private Object[][] consultarFilas(String sql) throws SQLException {
        java.util.ArrayList<Object[]> filas = new java.util.ArrayList<>();
        try (Connection c = conectar(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            int columnas = r.getMetaData().getColumnCount();
            while (r.next()) {
                Object[] fila = new Object[columnas];
                for (int i = 0; i < columnas; i++) fila[i] = r.getObject(i + 1);
                filas.add(fila);
            }
        }
        return filas.toArray(new Object[0][]);
    }

    public void solicitar(String material) throws SQLException {
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement("CALL solicitar_material(?)")) {
            p.setString(1, material);
            p.execute();
        } catch (SQLIntegrityConstraintViolationException ex) {
            if (ex.getErrorCode() == 1062) throw new SQLException("Ya tienes una solicitud pendiente para este material.");
            throw ex;
        }
    }

    public void resolverSolicitud(int id, boolean aprobar) throws SQLException {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                String alumno, material;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT alumno,material FROM solicitudes WHERE id=? AND estado='Pendiente' FOR UPDATE")) {
                    p.setInt(1, id);
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) throw new SQLException("La solicitud ya fue atendida.");
                        alumno = r.getString("alumno");
                        material = r.getString("material");
                    }
                }
                if (aprobar) prestar(c, alumno, material);
                try (PreparedStatement p = c.prepareStatement("UPDATE solicitudes SET estado=? WHERE id=?")) {
                    p.setString(1, aprobar ? "Aprobada" : "Rechazada");
                    p.setInt(2, id);
                    p.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private void cargarDatosIniciales() throws SQLException {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                try (Statement marca = c.createStatement()) {
                    if (marca.executeUpdate("INSERT IGNORE INTO conversion(version) VALUES(1)") == 0) {
                        c.commit();
                        return;
                    }
                }
                Biblioteca b;
                try {
                    b = GestorArchivos.cargarBinario();
                } catch (IOException | ClassNotFoundException ex) {
                    throw new SQLException("No se pudo importar bibliotech.dat.", ex);
                }
                for (Material m : b.getMateriales()) insertar(c, m);
                for (Alumno a : b.getAlumnos()) insertar(c, a);
                for (Bibliotecario empleado : b.getBibliotecarios()) insertar(c, empleado);
                for (Prestamo p : b.getPrestamos()) insertar(c, p);
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private static void insertar(Connection c, Material m) throws SQLException {
        if (m instanceof Libro) {
            Libro l = (Libro) m;
            try (PreparedStatement sentencia = c.prepareStatement("INSERT INTO materiales(codigo,titulo,tipo,disponibles,autor,isbn) VALUES(?,?,'Libro',?,?,?)")) {
                sentencia.setString(1, l.getCodigo());
                sentencia.setString(2, l.getTitulo());
                sentencia.setInt(3, l.getEjemplares());
                sentencia.setString(4, l.getAutor());
                sentencia.setString(5, l.getIsbn());
                sentencia.executeUpdate();
            }
        } else {
            Revista r = (Revista) m;
            try (PreparedStatement sentencia = c.prepareStatement("INSERT INTO materiales(codigo,titulo,tipo,disponibles,numero,mes,anio) VALUES(?,?,'Revista',?,?,?,?)")) {
                sentencia.setString(1, r.getCodigo());
                sentencia.setString(2, r.getTitulo());
                sentencia.setInt(3, r.esDisponible() ? 1 : 0);
                sentencia.setInt(4, r.getnumero());
                sentencia.setString(5, r.getMes());
                sentencia.setInt(6, r.getAnio());
                sentencia.executeUpdate();
            }
        }
    }

    private static void insertar(Connection c, Alumno a) throws SQLException {
        try (PreparedStatement sentencia = c.prepareStatement("INSERT INTO alumnos(codigo,id,nombre,correo,carrera,deuda) VALUES(?,?,?,?,?,?)")) {
            sentencia.setString(1, a.getCodigo());
            sentencia.setInt(2, a.getId());
            sentencia.setString(3, a.getNombre());
            sentencia.setString(4, a.getCorreo());
            sentencia.setString(5, a.getCarrera());
            sentencia.setDouble(6, a.getMultas());
            sentencia.executeUpdate();
        }
    }

    private static void insertar(Connection c, Bibliotecario b) throws SQLException {
        try (PreparedStatement sentencia = c.prepareStatement("INSERT INTO bibliotecarios(codigo,id,nombre,correo,turno,activo) VALUES(?,?,?,?,?,?)")) {
            sentencia.setString(1, b.getCodigoEmp());
            sentencia.setInt(2, b.getId());
            sentencia.setString(3, b.getNombre());
            sentencia.setString(4, b.getCorreo());
            sentencia.setString(5, b.getTurno());
            sentencia.setInt(6, b.estaActivo() ? 1 : 0);
            sentencia.executeUpdate();
        }
    }

    private static void insertar(Connection c, Prestamo p) throws SQLException {
        LocalDate fin = p.getFechaDevolucion();
        try (PreparedStatement sentencia = c.prepareStatement("INSERT INTO prestamos(alumno,material,inicio,limite,devolucion,multa) VALUES(?,?,?,?,?,?)")) {
            sentencia.setString(1, p.getAlumno().getCodigo());
            sentencia.setString(2, p.getMaterial().getCodigo());
            sentencia.setString(3, p.getFechaPrestamo().toString());
            sentencia.setString(4, p.getFechaLimite().toString());
            sentencia.setString(5, fin == null ? null : fin.toString());
            sentencia.setDouble(6, p.getMulta());
            sentencia.executeUpdate();
        }
    }

    private String siguienteCodigoMaterial(Connection c, boolean libro) throws SQLException {
        String prefijo = libro ? "L" : "R";
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(codigo,2) AS UNSIGNED)),0)+1 "
                + "FROM materiales WHERE codigo REGEXP ?";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, "^" + prefijo + "[0-9]{1,9}$");
            try (ResultSet r = p.executeQuery()) {
                r.next();
                return prefijo + String.format(java.util.Locale.ROOT, "%03d", r.getLong(1));
            }
        }
    }

    public String siguienteCodigoMaterial(boolean libro) throws SQLException {
        try (Connection c = conectar()) {
            return siguienteCodigoMaterial(c, libro);
        }
    }

    public String registrarMaterial(boolean libro, String titulo, String autorNumero,
                                    String isbnMes, int ejemplaresAnio) throws SQLException {
        if (titulo.isBlank()) throw new SQLException("Escribe el título del material.");
        if (libro && ejemplaresAnio < 0) throw new SQLException("Los ejemplares no pueden ser negativos.");
        try (Connection c = conectar()) {
            for (int intento = 0; intento < 5; intento++) {
                String codigo = siguienteCodigoMaterial(c, libro);
                Material material = libro ? new Libro(codigo, titulo, autorNumero, isbnMes, ejemplaresAnio)
                        : new Revista(codigo, titulo, Integer.parseInt(autorNumero), isbnMes, ejemplaresAnio);
                try {
                    insertar(c, material);
                    return codigo;
                } catch (SQLIntegrityConstraintViolationException ex) {
                    if (ex.getErrorCode() != 1062 || intento == 4) throw ex;
                }
            }
        }
        throw new SQLException("Intenta registrar el material de nuevo.");
    }

    public void ajustarEjemplares(String codigo, int cambio) throws SQLException {
        if (cambio == 0) throw new SQLException("Indica cuántos ejemplares quieres añadir o retirar.");
        String sql = "UPDATE materiales SET disponibles=disponibles+? "
                + "WHERE codigo=? AND tipo='Libro' AND disponibles+? BETWEEN 0 AND 2147483647";
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, cambio);
            p.setString(2, codigo);
            p.setInt(3, cambio);
            if (p.executeUpdate() == 0)
                throw new SQLException("El ajuste excede los ejemplares disponibles o el material ya no es un libro del catálogo.");
        }
    }

    public void registrar(Material m) throws SQLException {
        try (Connection c = conectar()) {
            insertar(c, m);
        }
    }

    private int[] siguienteAlumno(Connection c) throws SQLException {
        String sql = "SELECT COALESCE(MAX(id),0)+1, COALESCE(MAX(CASE WHEN codigo REGEXP '^A[0-9]{1,9}$' "
                + "THEN CAST(SUBSTRING(codigo,2) AS UNSIGNED) END),0)+1 FROM alumnos";
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return new int[]{r.getInt(1), r.getInt(2)};
        }
    }

    public String siguienteCodigoAlumno() throws SQLException {
        try (Connection c = conectar()) {
            return String.format(java.util.Locale.ROOT, "A%03d", siguienteAlumno(c)[1]);
        }
    }

    public String registrarAlumno(String nombre, String correo, String carrera) throws SQLException {
        try (Connection c = conectar()) {
            for (int intento = 0; intento < 5; intento++) {
                int[] siguiente = siguienteAlumno(c);
                String codigo = String.format(java.util.Locale.ROOT, "A%03d", siguiente[1]);
                try {
                    insertar(c, new Alumno(siguiente[0], nombre, correo, codigo, carrera));
                    return codigo;
                } catch (SQLIntegrityConstraintViolationException ex) {
                    if (ex.getErrorCode() != 1062 || intento == 4) throw ex;
                }
            }
        }
        throw new SQLException("Intenta registrar al alumno de nuevo.");
    }

    public void eliminarPersona(String perfil, String codigo) throws SQLException {
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement("CALL eliminar_persona(?,?)")) {
            p.setString(1, perfil);
            p.setString(2, codigo);
            p.execute();
        }
    }

    public void eliminarMaterial(String codigo) throws SQLException {
        String sql = "DELETE FROM materiales WHERE codigo=?"
                + " AND NOT EXISTS (SELECT 1 FROM prestamos WHERE material=?)"
                + " AND NOT EXISTS (SELECT 1 FROM solicitudes WHERE material=?)";
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, codigo);
            p.setString(2, codigo);
            p.setString(3, codigo);
            if (p.executeUpdate() == 0)
                throw new SQLException("El material ya no existe o debe conservarse en el historial.");
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1451 || ex.getErrorCode() == 1217)
                throw new SQLException("El material debe conservarse en el historial.", ex);
            throw ex;
        }
    }

    public void registrar(Alumno a) throws SQLException {
        try (Connection c = conectar()) {
            insertar(c, a);
        }
    }

    public void registrar(Bibliotecario b) throws SQLException {
        try (Connection c = conectar()) {
            insertar(c, b);
        }
    }

    private static Material material(ResultSet r) throws SQLException {
        String cod = r.getString("codigo"), titulo = r.getString("titulo");
        if ("Libro".equals(r.getString("tipo"))) {
            return new Libro(cod, titulo, r.getString("autor"), r.getString("isbn"), r.getInt("disponibles"));
        }
        Revista revista = new Revista(cod, titulo, r.getInt("numero"), r.getString("mes"), r.getInt("anio"));
        if (r.getInt("disponibles") == 0) revista.prestar();
        return revista;
    }

    private static Alumno alumno(ResultSet r) throws SQLException {
        Alumno a = new Alumno(r.getInt("id"), r.getString("nombre"), r.getString("correo"),
                r.getString("codigo"), r.getString("carrera"));
        a.agregarMulta(r.getDouble("deuda"));
        return a;
    }

    private static Alumno buscarAlumno(Connection c, String codigo) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM alumnos WHERE codigo=? FOR UPDATE")) {
            p.setString(1, codigo.trim());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new SQLException("Alumno no encontrado.");
                return alumno(r);
            }
        }
    }

    private static Material buscarMaterial(Connection c, String codigo) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM materiales WHERE codigo=? FOR UPDATE")) {
            p.setString(1, codigo.trim());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new SQLException("Material no encontrado.");
                return material(r);
            }
        }
    }

    private static Prestamo prestamo(ResultSet r, Alumno a, Material m) throws SQLException {
        String fin = r.getString("devolucion");
        return new Prestamo(r.getInt("id"), a, m, LocalDate.parse(r.getString("inicio")), LocalDate.parse(r.getString("limite")),
                fin == null ? null : LocalDate.parse(fin), r.getDouble("multa"));
    }

    public Prestamo prestar(String alumno, String material) throws SQLException {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                Prestamo p = prestar(c, alumno, material);
                c.commit();
                return p;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private Prestamo prestar(Connection c, String alumno, String material) throws SQLException {
        Alumno a = buscarAlumno(c, alumno);
        if (!a.puedeSolicitarPrestamo()) throw new SQLException("El alumno tiene una multa pendiente.");
        Material m = buscarMaterial(c, material);
        try (PreparedStatement sentencia = c.prepareStatement("UPDATE materiales SET disponibles=disponibles-1 WHERE codigo=? AND disponibles>0")) {
            sentencia.setString(1, m.getCodigo());
            if (sentencia.executeUpdate() == 0) throw new SQLException("El material no tiene ejemplares disponibles.");
        }
        Prestamo p = new Prestamo(a, m);
        insertar(c, p);
        return p;
    }

    public Long diasRetraso(String alumno, String material) throws SQLException {
        String sql = "SELECT limite FROM prestamos WHERE alumno=? AND material=? AND devolucion IS NULL ORDER BY id LIMIT 1";
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, alumno.trim());
            p.setString(2, material.trim());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                return Math.max(0L, java.time.temporal.ChronoUnit.DAYS.between(r.getDate(1).toLocalDate(), LocalDate.now()));
            }
        }
    }

    public double devolver(String alumno, String material, int dias) throws SQLException {
        return devolver(alumno, material, dias, null);
    }

    public double devolver(Prestamo prestamo) throws SQLException {
        return devolver(prestamo.getAlumno().getCodigo(), prestamo.getMaterial().getCodigo(),
                0, prestamo.getIdBaseDatos());
    }

    private double devolver(String alumno, String material, int dias, Integer idSeleccionado) throws SQLException {
        if (dias < 0) throw new SQLException("Los días de retraso deben ser cero o más.");
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                Alumno a = buscarAlumno(c, alumno);
                Material m = buscarMaterial(c, material);
                int id;
                Prestamo prestamo;
                String filtro = idSeleccionado == null ? "" : " AND id=?";
                String sql = "SELECT * FROM prestamos WHERE alumno=? AND material=? AND devolucion IS NULL"
                        + filtro + " ORDER BY id LIMIT 1 FOR UPDATE";
                try (PreparedStatement p = c.prepareStatement(sql)) {
                    p.setString(1, a.getCodigo());
                    p.setString(2, m.getCodigo());
                    if (idSeleccionado != null) p.setInt(3, idSeleccionado);
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) throw new SQLException("No existe un préstamo activo para esos códigos.");
                        id = r.getInt("id");
                        prestamo = prestamo(r, a, m);
                    }
                }
                prestamo.registrarDevolucion(dias == 0 ? LocalDate.now() : prestamo.getFechaLimite().plusDays(dias));
                try (PreparedStatement sentencia = c.prepareStatement("UPDATE prestamos SET devolucion=?, multa=? WHERE id=?")) {
                    sentencia.setString(1, prestamo.getFechaDevolucion().toString());
                    sentencia.setDouble(2, prestamo.getMulta());
                    sentencia.setInt(3, id);
                    sentencia.executeUpdate();
                }
                try (PreparedStatement sentencia = c.prepareStatement("UPDATE materiales SET disponibles=disponibles+1 WHERE codigo=?")) {
                    sentencia.setString(1, m.getCodigo());
                    sentencia.executeUpdate();
                }
                try (PreparedStatement sentencia = c.prepareStatement("UPDATE alumnos SET deuda=deuda+? WHERE codigo=?")) {
                    sentencia.setDouble(1, prestamo.getMulta());
                    sentencia.setString(2, a.getCodigo());
                    sentencia.executeUpdate();
                }
                c.commit();
                return prestamo.getMulta();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void pagar(String codigo) throws SQLException {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement sentencia = c.prepareStatement("UPDATE alumnos SET deuda=0 WHERE codigo=?")) {
                    sentencia.setString(1, codigo.trim());
                    if (sentencia.executeUpdate() == 0) throw new SQLException("Alumno no encontrado.");
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public Biblioteca consultar() throws SQLException {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                Biblioteca b = new Biblioteca();
                try (Statement s = c.createStatement()) {
                    try (ResultSet r = s.executeQuery("SELECT * FROM materiales ORDER BY codigo")) {
                        while (r.next()) b.agregarMaterial(material(r));
                    }
                    try (ResultSet r = s.executeQuery("SELECT * FROM alumnos ORDER BY codigo")) {
                        while (r.next()) b.agregarAlumno(alumno(r));
                    }
                    try (ResultSet r = s.executeQuery("SELECT * FROM bibliotecarios ORDER BY codigo")) {
                        while (r.next()) {
                            Bibliotecario emp = new Bibliotecario(r.getInt("id"), r.getString("nombre"),
                                    r.getString("correo"), r.getString("turno"), r.getString("codigo"));
                            emp.setActivo(r.getBoolean("activo"));
                            b.registrarBibliotecario(emp);
                        }
                    }
                    try (ResultSet r = s.executeQuery("SELECT * FROM prestamos ORDER BY id")) {
                        while (r.next()) b.getPrestamos().add(prestamo(r, b.buscarAlumno(r.getString("alumno")),
                                b.buscarMaterialPorCodigo(r.getString("material"))));
                    }
                }
                c.commit();
                return b;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
    }
}
