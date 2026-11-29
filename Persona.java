package PROYECTO_DSOO;
import java.io.Serializable;
public abstract class Persona implements Serializable {
    private static final long serialVersionUID = 1L;
    private int id;
    private String nombre;
    private String correo;

    public Persona(int id, String nombre, String correo) {
        this.id=id;
        this.nombre=nombre;
        this.correo=correo;
    }
    public int getId() {
        return id;
    }
    public String getNombre() {
        return nombre;
    }

    public String getCorreo() {
        return correo;
    }
    public abstract String getRol();
}
