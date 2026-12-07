package arch;
import java.io.*;
public class GestorArchivos {
    private static final String DATOS = "bibliotech.dat";
    private static final String REPORTE = "reporte_bibliotech.txt";

    static File archivoLocal(String nombre) {
        File proyecto = new File("PROYECTO_DSOO");
        if (new File(proyecto, "iniciar.bat").isFile()) return new File(proyecto, nombre);
        return new File(nombre);
    }

    public static void guardarBinario(Biblioteca biblioteca) throws IOException {
        try (ObjectOutputStream salida = new ObjectOutputStream(new FileOutputStream(archivoLocal(DATOS)))) {
            salida.writeObject(biblioteca);
        }
    }
    public static Biblioteca cargarBinario() throws IOException, ClassNotFoundException {
        File archivo = archivoLocal(DATOS);
        if (archivo.exists()) {
            try (ObjectInputStream entrada = new ObjectInputStream(new FileInputStream(archivo)) {
                @Override
                protected Class<?> resolveClass(ObjectStreamClass clase) throws IOException, ClassNotFoundException {
                    // Los respaldos anteriores pueden usar otro nombre de paquete.
                    String nombre = clase.getName();
                    if (nombre.startsWith("copia.") || (nombre.startsWith("PROYECTO_DSOO.")
                            && !nombre.startsWith("PROYECTO_DSOO.src.java."))) {
                        return Class.forName("PROYECTO_DSOO.src.java." + nombre.substring(nombre.lastIndexOf('.') + 1));
                    }
                    return super.resolveClass(clase);
                }
            }) {
                Object objeto = entrada.readObject();
                if (objeto instanceof Biblioteca) {
                    return (Biblioteca) objeto;
                }
                throw new IOException("El archivo no contiene una biblioteca.");
            }
        }
        Biblioteca biblioteca = new Biblioteca();
        biblioteca.agregarMaterial(new Libro("L001", "El Aleph", "Jorge Luis Borges", "9788499089515", 2));
        biblioteca.agregarMaterial(new Revista("R001", "Ciencia Hoy", 1, "Marzo", 2026));
        biblioteca.agregarAlumno(new Alumno(1, "Ana Flores", "ana@example.com", "A001", "Sistemas"));
        biblioteca.registrarBibliotecario(new Bibliotecario(2, "Luis Soto", "luis@example.com", "Tarde", "B001"));
        return biblioteca;
    }
    public static void exportarTexto(Biblioteca biblioteca) throws IOException {
        exportarTexto(biblioteca, archivoLocal(REPORTE), false);
    }

    public static void exportarReporteAdmin(Biblioteca biblioteca, File archivo) throws IOException {
        exportarTexto(biblioteca, archivo, true);
    }

    private static void exportarTexto(Biblioteca biblioteca, File archivo, boolean admin) throws IOException {
        try (PrintWriter salida = new PrintWriter(new OutputStreamWriter(new FileOutputStream(archivo), "UTF-8"))) {
            if (admin) {
                salida.println("BIBLIOTECH - REPORTE GENERAL");
                salida.println("Fecha: " + java.time.LocalDate.now());
                salida.printf("Bibliotecarios: %d | Alumnos: %d | Materiales: %d | Préstamos: %d%n",
                        biblioteca.getBibliotecarios().size(), biblioteca.getAlumnos().size(),
                        biblioteca.getMateriales().size(), biblioteca.getPrestamos().size());
                salida.println();
                salida.println("BIBLIOTECARIOS");
                for (Bibliotecario b : biblioteca.getBibliotecarios()) {
                    salida.println(b.getCodigoEmp() + " | " + b.getNombre()
                            + " | " + (b.estaActivo() ? "Habilitado" : "Deshabilitado"));
                }
                salida.println();
            }
            salida.println("CATÁLOGO DE MATERIALES");
            for (Material material : biblioteca.getMateriales()) {
                salida.println(material.generarResumen());
            }
            salida.println();
            salida.println("ALUMNOS REGISTRADOS");
            for (Alumno alumno : biblioteca.getAlumnos()) {
                salida.println(alumno.generarResumen());
            }
            salida.println();
            salida.println("HISTORIAL DE PRÉSTAMOS");
            for (Prestamo prestamo : biblioteca.getPrestamos()) {
                if (admin) {
                    salida.print(prestamo.getAlumno().getCodigo() + " | " + prestamo.getMaterial().getCodigo()
                            + " | Prestado: " + prestamo.getFechaPrestamo()
                            + " | Vence: " + prestamo.getFechaLimite() + " | ");
                }
                salida.println(prestamo.generarResumen());
            }
            if (salida.checkError()) {
                throw new IOException("No se pudo completar el reporte.");
            }
        }
    }
}
