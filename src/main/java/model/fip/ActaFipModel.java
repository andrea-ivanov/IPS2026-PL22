package model.fip;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import model.profesor.ProfesorDTO;
import repository.ActaFipRepository;
import repository.InscripcionFipRepository;
import util.Database;
import util.exception.ValidationException;

/**
 * Lógica de negocio de la calificación de los asistentes de una FIP (HU 37150).
 * - Solo el responsable de la FIP (profesor de plantilla o formador externo) ve
 * a sus asistentes y los califica
 * - Cada asistente es APTO o NO_APTO; mientras no se califica sigue PENDIENTE y
 * no se puede volver a PENDIENTE
 * - Se califica desde el fin de la FIP hasta DIAS_CALIFICACION_FIP días
 * después, como el acta de una
 * microcredencial, y siempre que el acta no esté cerrada (fechaCierreActa
 * nula). Dentro del plazo se puede
 * cambiar una calificación ya puesta
 */
public class ActaFipModel {
	public static final int DIAS_CALIFICACION_FIP = 15;
	public static final String PENDIENTE = "PENDIENTE";
	public static final String APTO = "APTO";
	public static final String NO_APTO = "NO_APTO";
	private static final Set<String> CALIFICACIONES = Set.of(APTO, NO_APTO);

	private final Database db;
	private final ActaFipRepository repository;
	private final InscripcionFipRepository inscripcionRepository;

	public ActaFipModel(Database db) {
		this.db = db;
		this.repository = new ActaFipRepository(db);
		this.inscripcionRepository = new InscripcionFipRepository(db);
	}

	// =========================================================================
	// Consulta
	// =========================================================================

	/** FIP de las que es responsable el profesor o el formador externo */
	public List<FipActaDisplayDTO> getFipsDelResponsable(ProfesorDTO responsable) {
		comprobarResponsable(responsable);
		return repository.findFipsDelResponsable(responsable.getProfesorId(), responsable.isEsExterno(), PENDIENTE);
	}

	/**
	 * La FIP, si es de ese responsable.
	 * 
	 * @throws ValidationException si no existe o es de otro responsable
	 */
	public FipActaDisplayDTO getFipDelResponsable(ProfesorDTO responsable, String fipId) {
		comprobarResponsable(responsable);
		FipActaDisplayDTO fip = repository.findFipDelResponsable(fipId, responsable.getProfesorId(),
				responsable.isEsExterno(), PENDIENTE);
		if (fip == null) {
			throw new ValidationException("Solo el responsable de la FIP puede ver y calificar a sus asistentes");
		}
		return fip;
	}

	/**
	 * Asistentes de la FIP con su resultado, por fecha de inscripción.
	 * 
	 * @throws ValidationException si la FIP no es de ese responsable
	 */
	public List<InscritoFipDTO> getAsistentes(ProfesorDTO responsable, String fipId) {
		getFipDelResponsable(responsable, fipId);
		return inscripcionRepository.findInscritos(fipId);
	}

	// =========================================================================
	// Calificación
	// =========================================================================

	/**
	 * Guarda las calificaciones (clave: inscripcionId, valor: APTO o NO_APTO). Se
	 * validan todas antes de guardar y
	 * se guardan en una única transacción: o todas o ninguna. La FIP se vuelve a
	 * leer dentro de la transacción para
	 * no calificar un acta que se haya cerrado mientras tanto.
	 * 
	 * @throws ValidationException si no hay nada que guardar, la FIP no es del
	 *                             responsable, está fuera de plazo o
	 *                             con el acta cerrada, alguna calificación no es
	 *                             válida o alguna inscripción no es de la FIP
	 */
	public void calificar(ProfesorDTO responsable, String fipId, Map<String, String> calificaciones, String fechaHoy) {
		comprobarResponsable(responsable);
		if (calificaciones == null || calificaciones.isEmpty()) {
			throw new ValidationException("No hay ninguna calificación que guardar");
		}
		for (Map.Entry<String, String> c : calificaciones.entrySet()) {
			// Set.of lanza NullPointerException con contains(null): el nulo se comprueba
			// antes
			if (c.getValue() == null || !CALIFICACIONES.contains(c.getValue())) {
				throw new ValidationException("La calificación de la inscripción " + c.getKey()
						+ " debe ser APTO o NO APTO");
			}
		}

		db.enTransaccion(conn -> {
			FipActaDisplayDTO fip = repository.findFipDelResponsable(conn, fipId, responsable.getProfesorId(),
					responsable.isEsExterno(), PENDIENTE);
			if (fip == null) {
				throw new ValidationException("Solo el responsable de la FIP puede ver y calificar a sus asistentes");
			}
			comprobarPlazo(fip, fechaHoy);
			for (Map.Entry<String, String> c : calificaciones.entrySet()) {
				if (repository.actualizarResultado(conn, fipId, c.getKey(), c.getValue()) == 0) {
					// se lanza dentro de la transacción para deshacer las calificaciones ya
					// guardadas
					throw new ValidationException("La inscripción " + c.getKey() + " no es de la FIP " + fipId);
				}
			}
			return null;
		});
	}

	/**
	 * Cierre automático (cierreAutomatico = 1): las actas de FIP abiertas cuyo
	 * plazo de calificación
	 * (DIAS_CALIFICACION_FIP días tras fechaFin) venció antes de fechaHoy se
	 * cierran con fecha fin + 15 días,
	 * pasando las inscripciones que seguían PENDIENTES a NO_APTO.
	 * Se ejecuta al arrancar, al recargar la BD y al cambiar la fecha del sistema.
	 * 
	 * @return el número de actas cerradas
	 */
	public int cerrarActasVencidas(String fechaHoy) {
		return db.enTransaccion(conn -> {
			repository.marcarPendientesComoNoAptoVencidas(conn, fechaHoy, DIAS_CALIFICACION_FIP, PENDIENTE, NO_APTO);
			return repository.cerrarActasVencidas(conn, fechaHoy, DIAS_CALIFICACION_FIP);
		});
	}

	// =========================================================================
	// Reglas
	// =========================================================================

	/** El acta está abierta mientras no tiene fecha de cierre */
	public static boolean actaAbierta(FipActaDisplayDTO fip) {
		return actaAbierta(fip.getFechaCierreActa());
	}

	/**
	 * Igual que la anterior a partir de la fecha de cierre; la usa también la
	 * consulta del asistente (HU 37151)
	 */
	public static boolean actaAbierta(String fechaCierreActa) {
		return fechaCierreActa == null;
	}

	/**
	 * Con el acta abierta, desde el fin de la FIP hasta el último día del plazo
	 * (ambos incluidos)
	 */
	public static boolean puedeCalificar(FipActaDisplayDTO fip, String fechaHoy) {
		return actaAbierta(fip) && fechaHoy.compareTo(fip.getFechaFin()) >= 0
				&& fechaHoy.compareTo(finPlazoCalificacion(fip)) <= 0;
	}

	/** Último día para calificar: fin de la FIP + 15 días */
	public static String finPlazoCalificacion(FipActaDisplayDTO fip) {
		return LocalDate.parse(fip.getFechaFin()).plusDays(DIAS_CALIFICACION_FIP).toString();
	}

	private static void comprobarPlazo(FipActaDisplayDTO fip, String fechaHoy) {
		if (!actaAbierta(fip)) {
			throw new ValidationException("El acta de la FIP se cerró el " + fip.getFechaCierreActa()
					+ ": las calificaciones ya no se pueden cambiar");
		}
		if (fechaHoy.compareTo(fip.getFechaFin()) < 0) {
			throw new ValidationException("La FIP todavía no ha terminado (fin: " + fip.getFechaFin()
					+ "): no se puede calificar a los asistentes");
		}
		if (fechaHoy.compareTo(finPlazoCalificacion(fip)) > 0) {
			throw new ValidationException("El plazo para calificar terminó el " + finPlazoCalificacion(fip));
		}
	}

	private static void comprobarResponsable(ProfesorDTO responsable) {
		if (responsable == null || responsable.getProfesorId() == null) {
			throw new ValidationException("Falta el responsable de la FIP");
		}
	}
}
