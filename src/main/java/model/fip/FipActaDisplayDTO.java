package model.fip;

import lombok.Getter;
import lombok.Setter;

/**
 * Datos de una FIP para calificar a sus asistentes (fechaCierreActa nula indica acta abierta).
 * Los nombres de los atributos coinciden con los alias de la query para DbUtils.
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
