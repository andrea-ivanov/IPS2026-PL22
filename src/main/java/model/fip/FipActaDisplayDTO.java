package model.fip;

import lombok.Getter;
import lombok.Setter;

/**
 * Una FIP tal y como la ve su responsable para calificar a los asistentes (HU 37150).
 * Los nombres de los atributos coinciden con las columnas y alias de la query para que DbUtils los mapee.
 * fechaCierreActa nula: el acta sigue abierta.
 */
@Getter @Setter
public class FipActaDisplayDTO {
	private String fipId;
	private String nombre;
	private String fechaInicio;
	private String fechaFin;
	private String fechaCierreActa;
	private int asistentes;
	private int pendientes;
}
