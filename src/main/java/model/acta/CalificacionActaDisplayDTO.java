package model.acta;

import lombok.*;

/**
 * Nota de un alumno en un acta (texto para la tabla: vacía si no está calificado, NP si no presentado).
 * Los nombres de los atributos coinciden con los alias de la query para DbUtils.
 */
@Getter @Setter
public class CalificacionActaDisplayDTO {
    private String matriculaId;
    private String alumnoId;
    private String alumno;
    private String dni;
    private String nota;

    public CalificacionActaDisplayDTO() {
        super();
    }

    public CalificacionActaDisplayDTO(String matriculaId, String alumnoId, String alumno, String dni, String nota) {
        super();
        this.matriculaId = matriculaId;
        this.alumnoId = alumnoId;
        this.alumno = alumno;
        this.dni = dni;
        this.nota = nota;
    }
}
