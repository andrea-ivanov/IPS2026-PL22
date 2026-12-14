package model.fip;

/**
 * Tipo de usuario participante en una FIP:
 * - ALUMNO: requiere contrato vigente en la fecha de inicio de la FIP.
 * - PROFESOR: profesor de plantilla (salvo que sea el responsable de la FIP).
 * - FORMADOR_EXTERNO: solo imparte FIP, no puede matricularse como asistente.
 */
public enum TipoUsuarioFIP {
	ALUMNO,
	PROFESOR,
	FORMADOR_EXTERNO;

	public boolean esMatriculable() {
		return this != FORMADOR_EXTERNO;
	}
}
