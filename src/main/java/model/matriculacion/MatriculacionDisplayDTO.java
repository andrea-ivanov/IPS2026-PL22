package model.matriculacion;

import lombok.*;

/**
 * Una fila de matrícula para las vistas de administración (alumnos de una
 * asignatura) y de estudiante (Mis Matrículas).
 * Los nombres de los atributos coinciden con los alias de las queries del
 * repositorio para que DbUtils los mapee.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatriculacionDisplayDTO {
	private String id;
	private String nombreAlumno;
	private String idCurso;
	private String email;
	private String estado;
	private String grado;
	private String curso;
	private String fecha;
	private String anioAcademicoId;
	private int anio;
	private int numMatricula;
}
