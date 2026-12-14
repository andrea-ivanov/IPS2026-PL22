package repository;

import static util.DbUtil.update;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.BeanHandler;

import model.fip.FipActaDisplayDTO;
import util.Database;

/**
 * Acceso a datos de la calificación de los asistentes de una FIP (HU 37150): FIP de un responsable y
 * resultado (APTO / NO_APTO) de cada inscripción. Solo SQL y mapeo a DTO; las reglas están en ActaFipModel.
 * El responsable es un profesor (Fip.profesorId) o un formador externo (Fip.formadorExternoId): se filtra por la
 * columna que corresponde, sin deducirla del formato del id.
 */
public class ActaFipRepository {
	private static final String SELECT_FIP = "SELECT f.fipId, f.nombre, f.fechaInicio, f.fechaFin, f.fechaCierreActa, "
			+ "(SELECT COUNT(*) FROM InscripcionFip i WHERE i.fipId = f.fipId) AS asistentes, "
			+ "(SELECT COUNT(*) FROM InscripcionFip i WHERE i.fipId = f.fipId AND i.resultado = ?) AS pendientes "
			+ "FROM Fip f ";

	private final Database db;

	public ActaFipRepository(Database db) {
		this.db = db;
	}

	/** Columna de Fip con el responsable: nunca viene del usuario, así que se puede concatenar */
	private static String columnaResponsable(boolean esExterno) {
		return esExterno ? "f.formadorExternoId" : "f.profesorId";
	}

	/**
	 * FIP de las que es responsable el profesor o el formador externo, de la que termina más tarde a la que antes.
	 * @param pendiente resultado que cuenta como pendiente de calificar
	 */
	public List<FipActaDisplayDTO> findFipsDelResponsable(String responsableId, boolean esExterno, String pendiente) {
		return db.executeQueryPojo(FipActaDisplayDTO.class,
				SELECT_FIP + "WHERE " + columnaResponsable(esExterno) + " = ? ORDER BY f.fechaFin DESC, f.fipId DESC",
				pendiente, responsableId);
	}

	/** La FIP si existe y es de ese responsable; null si no */
	public FipActaDisplayDTO findFipDelResponsable(String fipId, String responsableId, boolean esExterno,
			String pendiente) {
		List<FipActaDisplayDTO> filas = db.executeQueryPojo(FipActaDisplayDTO.class,
				SELECT_FIP + "WHERE f.fipId = ? AND " + columnaResponsable(esExterno) + " = ?",
				pendiente, fipId, responsableId);
		return filas.isEmpty() ? null : filas.get(0);
	}

	/** Igual que la anterior, pero dentro de la transacción del modelo (lee el estado del acta al guardar) */
	public FipActaDisplayDTO findFipDelResponsable(Connection conn, String fipId, String responsableId,
			boolean esExterno, String pendiente) throws SQLException {
		return new QueryRunner().query(conn,
				SELECT_FIP + "WHERE f.fipId = ? AND " + columnaResponsable(esExterno) + " = ?",
				new BeanHandler<>(FipActaDisplayDTO.class), pendiente, fipId, responsableId);
	}

	/**
	 * Pone el resultado de una inscripción de la FIP (dentro de la transacción del modelo).
	 * @return filas cambiadas: 0 si la inscripción no es de esa FIP
	 */
	public int actualizarResultado(Connection conn, String fipId, String inscripcionId, String resultado)
			throws SQLException {
		return update(conn, "UPDATE InscripcionFip SET resultado = ? WHERE inscripcionId = ? AND fipId = ?",
				resultado, inscripcionId, fipId);
	}

	/**
	 * Pasa a NO_APTO las inscripciones que siguen PENDIENTES en las actas de FIP abiertas cuyo plazo de
	 * calificación venció antes de fechaHoy. Va antes que cerrarActasVencidas, que es la que fija fechaCierreActa.
	 */
	public int marcarPendientesComoNoAptoVencidas(Connection conn, String fechaHoy, int dias, String pendiente,
			String noApto) throws SQLException {
		return update(conn, "UPDATE InscripcionFip SET resultado = ? "
				+ "WHERE resultado = ? AND fipId IN ("
				+ "SELECT fipId FROM Fip WHERE fechaCierreActa IS NULL AND date(fechaFin, '+' || ? || ' days') < ?)",
				noApto, pendiente, dias, fechaHoy);
	}

	/**
	 * Cierra (cierreAutomatico = 1) las actas de FIP abiertas (fechaCierreActa IS NULL) cuyo plazo de
	 * calificación venció antes de fechaHoy (date(fechaFin, '+dias days') < fechaHoy), fijando fechaCierreActa
	 * al último día del plazo (fechaFin + dias).
	 * @return número de actas cerradas
	 */
	public int cerrarActasVencidas(Connection conn, String fechaHoy, int dias) throws SQLException {
		return update(conn, "UPDATE Fip "
				+ "SET fechaCierreActa = date(fechaFin, '+' || ? || ' days'), cierreAutomatico = 1 "
				+ "WHERE fechaCierreActa IS NULL AND date(fechaFin, '+' || ? || ' days') < ?",
				dias, dias, fechaHoy);
	}
}
