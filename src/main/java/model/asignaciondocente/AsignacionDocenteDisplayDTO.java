package model.asignaciondocente;

import lombok.*;

/**
 * Grupo que imparte un profesor con su rol en la asignatura (grados separados por comas).
 * Los nombres de los atributos coinciden con los alias de la query para DbUtils.
 */
@Getter @Setter
public class AsignacionDocenteDisplayDTO {
    private String cursoId;
    private String curso;
    private String grado;
    private String grupoCodigo;
    private String tipo;
    private String rol;

    public AsignacionDocenteDisplayDTO() {
        super();
    }

    public AsignacionDocenteDisplayDTO(String cursoId, String curso, String grado, String grupoCodigo, String tipo, String rol) {
        super();
        this.cursoId = cursoId;
        this.curso = curso;
        this.grado = grado;
        this.grupoCodigo = grupoCodigo;
        this.tipo = tipo;
        this.rol = rol;
    }

    public RolDocente getRolDocente() {
        return RolDocente.fromString(rol);
    }
}
