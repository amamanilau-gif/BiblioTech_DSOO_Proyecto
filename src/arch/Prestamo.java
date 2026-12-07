package arch;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Prestamo implements Reportable, Serializable {
    private static final long serialVersionUID = 1L;
    private transient int idBaseDatos;
    private Alumno alumno;
    private Material material;
    private LocalDate fechaPrestamo;
    private LocalDate fechaLimite;
    private LocalDate fechaDevolucion;
    private double multa;
    private static final double TARIFA_DIARIA=2.50;

    public Prestamo(Alumno alumno, Material material) {
        this.alumno=alumno;
        this.material=material;
        this.fechaPrestamo=LocalDate.now();
        this.fechaLimite=this.fechaPrestamo.plusDays(material.getDias());
        this.fechaDevolucion=null;
        this.multa=0.0;
    }
    Prestamo(Alumno alumno, Material material, LocalDate inicio, LocalDate limite,
             LocalDate devolucion, double multa) {
        this.alumno = alumno;
        this.material = material;
        this.fechaPrestamo = inicio;
        this.fechaLimite = limite;
        this.fechaDevolucion = devolucion;
        this.multa = multa;
    }
    Prestamo(int id, Alumno alumno, Material material, LocalDate inicio, LocalDate limite,
             LocalDate devolucion, double multa) {
        this(alumno, material, inicio, limite, devolucion, multa);
        this.idBaseDatos = id;
    }
    int getIdBaseDatos() {
        return idBaseDatos;
    }
    public long getDiasRetraso() {
        LocalDate fechaRef = fechaDevolucion == null ? LocalDate.now() : fechaDevolucion;
        return Math.max(0, ChronoUnit.DAYS.between(fechaLimite, fechaRef));
    }
    public double calcularMulta() {
        return getDiasRetraso() * TARIFA_DIARIA;
    }
    public void registrarDevolucion() {
        registrarDevolucion(LocalDate.now());
    }  
    public void registrarDevolucion(LocalDate fechaReal) {
        this.fechaDevolucion=fechaReal;
        this.multa=calcularMulta();
        if (this.multa>0) {
            this.alumno.agregarMulta(this.multa);
        }
        this.material.devolver();
    }
    public Alumno getAlumno() {
        return alumno;
    }
    public Material getMaterial() {
        return material;
    }
    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }
    public LocalDate getFechaLimite() {
        return fechaLimite;
    }
    public LocalDate getFechaDevolucion() {
        return fechaDevolucion;
    }
    public double getMulta() {
        return multa;
    }
    public boolean estaActivo() {
        return fechaDevolucion == null;
    }
    @Override 
    public String generarResumen() {
        String estado;
        if(estaActivo()) {
            estado="Activo (Vence: "+fechaLimite+")";
        } else {
            estado="Devuelto ("+fechaDevolucion+")";
        }
        return "Alumno: " + alumno.getNombre() + " | Material: " + material.getTitulo() +
               " | Estado: " + estado + " | Multa: S/ " + String.format("%.2f", multa);
    }
}
