package PROYECTO_DSOO;
import java.io.*;
public class GestorArchivos {
    private static final String DATOS = "bibliotech.dat";
    private static final String REPORTE = "reporte_bibliotech.txt";

    public static void guardarBinario(Biblioteca biblioteca) throws IOException {
        try (ObjectOutputStream salida = new ObjectOutputStream(new FileOutputStream(DATOS))) {
            salida.writeObject(biblioteca);
        }
    }
    public static Biblioteca cargarBinario() throws IOException, ClassNotFoundException {
        File archivo = new File(DATOS);
        if (archivo.exists()) {
            try (ObjectInputStream entrada = new ObjectInputStream(new FileInputStream(archivo))) {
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
        try (PrintWriter salida = new PrintWriter(new FileWriter(REPORTE))) {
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
                salida.println(prestamo.generarResumen());
            }
            if (salida.checkError()) {
                throw new IOException("No se pudo completar el reporte.");
            }
        }
    }
}