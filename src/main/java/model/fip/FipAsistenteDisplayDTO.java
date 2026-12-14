package model.fip;

import lombok.Getter;
import lombok.Setter;

/**
 * Datos de una FIP para un profesor inscrito como asistente.
 * Los nombres de los atributos coinciden con las columnas SQL para DbUtils; InscripcionFIPModel
 * oculta el resultado como PENDIENTE mientras el acta siga abierta.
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
