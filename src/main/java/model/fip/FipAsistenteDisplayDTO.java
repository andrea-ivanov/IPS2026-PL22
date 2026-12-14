package model.fip;

import lombok.Getter;
import lombok.Setter;

/**
 * Una FIP tal y como la ve un profesor inscrito como asistente (HU 37151).
 * Los nombres de los atributos coinciden con las columnas de la query para que DbUtils los mapee.
 * El repositorio devuelve el resultado real; InscripcionFIPModel lo cambia a PENDIENTE mientras el acta esté abierta
 * (fechaCierreActa nula), así que fuera del modelo el resultado ya es el que puede ver el asistente.
 */
@Getter @Setter
public class FipAsistenteDisplayDTO {
	private String fipId;
	private String nombre;
	private String fechaInicio;
	private String fechaFin;
	private String fechaCierreActa;
	private String resultado;
}
