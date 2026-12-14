package model.profesor;

import lombok.*;

/**
 * Profesor para los combos (muestra su toString para conservar el id en el objeto).
 * esExterno indica formador externo, cuyo profesorId corresponde a formadorExternoId.
 */
@Getter @Setter
public class ProfesorDTO {
    private String profesorId;
    private String nombre;
    private String apellidos;
    private boolean esExterno;

    public ProfesorDTO() {
        super();
    }

    public ProfesorDTO(String profesorId, String nombre, String apellidos) {
        super();
        this.profesorId = profesorId;
        this.nombre = nombre;
        this.apellidos = apellidos;
    }

    @Override
    public String toString() {
        return profesorId + " - " + nombre + " " + apellidos + (esExterno ? " (externo)" : "");
    }
}
