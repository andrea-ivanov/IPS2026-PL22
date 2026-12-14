package model.contrato;

/**
 * Contrato de un alumno (sus atributos coinciden con los alias SQL para DbUtils).
 */
public class ContratoAlumnoDTO {
	private String contratoId;
	private String alumnoId;
	private String descripcion;
	private String fechaInicio;
	private String fechaFin;

	public ContratoAlumnoDTO() {
		super();
	}

	public ContratoAlumnoDTO(String contratoId, String alumnoId, String descripcion, String fechaInicio,
			String fechaFin) {
		this.contratoId = contratoId;
		this.alumnoId = alumnoId;
		this.descripcion = descripcion;
		this.fechaInicio = fechaInicio;
		this.fechaFin = fechaFin;
	}

	public String getContratoId() {
		return contratoId;
	}

	public void setContratoId(String contratoId) {
		this.contratoId = contratoId;
	}

	public String getAlumnoId() {
		return alumnoId;
	}

	public void setAlumnoId(String alumnoId) {
		this.alumnoId = alumnoId;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public String getFechaInicio() {
		return fechaInicio;
	}

	public void setFechaInicio(String fechaInicio) {
		this.fechaInicio = fechaInicio;
	}

	public String getFechaFin() {
		return fechaFin;
	}

	public void setFechaFin(String fechaFin) {
		this.fechaFin = fechaFin;
	}
}
