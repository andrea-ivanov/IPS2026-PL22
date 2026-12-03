package model.fip;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.profesor.ProfesorDTO;
import util.Database;
import util.exception.ValidationException;

/**
 * Pruebas de la HU 37150: el responsable de una FIP (profesor o formador externo) califica a los asistentes como
 * APTO o NO APTO, desde el fin de la FIP hasta 15 días después y con el acta abierta.
 * Cada prueba parte de sus propios datos (loadCleanDatabase), independientes de data.sql
 */
public class ActaFipModelTest {
	private static final String HOY = "2026-11-20";
	private static final String SOLO_RESPONSABLE = "Solo el responsable de la FIP";
	private static final ProfesorDTO P001 = profesor("P001", false);
	private static final ProfesorDTO P002 = profesor("P002", false);
	private static final ProfesorDTO FE001 = profesor("FE001", true);

	private static Database db = new Database("jdbc:sqlite:TestDB.db?foreign_keys=true");
	private ActaFipModel model;

	@BeforeEach
	public void setUp() {
		db.createDatabase(false);
		loadCleanDatabase(db);
		model = new ActaFipModel(db);
	}

	/**
	 * Datos de prueba:
	 * - FIP001 (P001) termina el 2026-11-15, plazo hasta el 2026-11-30: IF001 AL1 y IF002 P002 PENDIENTES, IF003 AL2 APTO
	 * - FIP002 (formador externo FE001) termina el 2026-11-20: IF004 AL1 PENDIENTE
	 * - FIP003 (P001) con el acta cerrada el 2026-10-25: IF005 AL2 APTO
	 * - FIP004 (P002) termina el 2026-11-15: IF006 AL1 PENDIENTE
	 */
	public static void loadCleanDatabase(Database db) {
		db.executeBatch(new String[] {
				"DELETE FROM InscripcionFip", "DELETE FROM Fip", "DELETE FROM FormadorExterno",
				"DELETE FROM ContratoAlumno", "DELETE FROM MatriculaMicrocredencial", "DELETE FROM Microcredencial",
				"DELETE FROM Calificacion", "DELETE FROM MatriculaGrupo", "DELETE FROM MatriculaCurso",
				"DELETE FROM Matricula", "DELETE FROM Alumno", "DELETE FROM PropuestaCurso", "DELETE FROM Imparte",
				"DELETE FROM Grupo", "DELETE FROM Acta", "DELETE FROM Convocatoria", "DELETE FROM GradoCurso",
				"DELETE FROM Curso", "DELETE FROM Profesor",
				"INSERT INTO Profesor VALUES ('P001','10000001A','Ana','Garcia','p001@uni.es')",
				"INSERT INTO Profesor VALUES ('P002','10000002B','Luis','Fernandez','p002@uni.es')",
				"INSERT INTO FormadorExterno VALUES ('FE001','Elena','Vega Morales','elena.vega@formacion.es')",
				"INSERT INTO Alumno VALUES ('AL1','20000001A','Marta','Alonso','al1@uni.es')",
				"INSERT INTO Alumno VALUES ('AL2','20000002B','Pablo','Blanco','al2@uni.es')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP001','Excel','P001','2026-10-01','2026-11-10','2026-11-15')",
				"INSERT INTO Fip (fipId, nombre, formadorExternoId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP002','Ciberseguridad','FE001','2026-10-01','2026-11-16','2026-11-20')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin, fechaCierreActa) "
						+ "VALUES ('FIP003','Word','P001','2026-09-01','2026-10-10','2026-10-20','2026-10-25')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP004','Moodle','P002','2026-10-01','2026-11-10','2026-11-15')",
				"INSERT INTO InscripcionFip VALUES ('IF001','FIP001','AL1',NULL,'2026-10-02','PENDIENTE')",
				"INSERT INTO InscripcionFip VALUES ('IF002','FIP001',NULL,'P002','2026-10-03','PENDIENTE')",
				"INSERT INTO InscripcionFip VALUES ('IF003','FIP001','AL2',NULL,'2026-10-04','APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF004','FIP002','AL1',NULL,'2026-10-05','PENDIENTE')",
				"INSERT INTO InscripcionFip VALUES ('IF005','FIP003','AL2',NULL,'2026-09-05','APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF006','FIP004','AL1',NULL,'2026-10-05','PENDIENTE')",
		});
	}

	private static ProfesorDTO profesor(String id, boolean esExterno) {
		ProfesorDTO p = new ProfesorDTO(id, "Nombre", "Apellidos");
		p.setEsExterno(esExterno);
		return p;
	}

	private static Map<String, String> calificaciones(String... pares) {
		Map<String, String> mapa = new LinkedHashMap<>();
		for (int i = 0; i < pares.length; i += 2) {
			mapa.put(pares[i], pares[i + 1]);
		}
		return mapa;
	}

	private String resultado(String inscripcionId) {
		return db.executeQueryArray("SELECT resultado FROM InscripcionFip WHERE inscripcionId = ?", inscripcionId)
				.get(0)[0].toString();
	}

	private void assertError(String mensaje, Runnable accion) {
		ValidationException e = assertThrows(ValidationException.class, accion::run);
		assertTrue(e.getMessage().contains(mensaje), "Mensaje inesperado: " + e.getMessage());
	}

	// //////////////////////////////////////////////
	// Consulta
	// //////////////////////////////////////////////

	@Test
	public void testFipsDelProfesorYDelFormadorExterno() {
		List<FipActaDisplayDTO> deP001 = model.getFipsDelResponsable(P001);
		assertEquals(List.of("FIP001", "FIP003"), deP001.stream().map(FipActaDisplayDTO::getFipId).toList());
		assertEquals(3, deP001.get(0).getAsistentes());
		assertEquals(2, deP001.get(0).getPendientes());
		assertEquals(List.of("FIP002"),
				model.getFipsDelResponsable(FE001).stream().map(FipActaDisplayDTO::getFipId).toList());
	}

	@Test
	public void testAsistentesDeSuFip() {
		List<InscritoFipDTO> asistentes = model.getAsistentes(P001, "FIP001");
		assertEquals(List.of("IF001", "IF002", "IF003"),
				asistentes.stream().map(InscritoFipDTO::getInscripcionId).toList());
		assertEquals("PROFESOR", asistentes.get(1).getTipo());
	}

	@Test
	public void testOtroResponsableNoVeLosAsistentes() {
		assertError(SOLO_RESPONSABLE, () -> model.getAsistentes(P002, "FIP001"));
		// mismo id pero como formador externo: no es el responsable
		assertError(SOLO_RESPONSABLE, () -> model.getAsistentes(profesor("P001", true), "FIP001"));
		assertError(SOLO_RESPONSABLE, () -> model.getAsistentes(P001, "NOEXISTE"));
	}

	// //////////////////////////////////////////////
	// Calificación: clases válidas
	// //////////////////////////////////////////////

	@Test
	public void testProfesorCalificaAptoYNoApto() {
		model.calificar(P001, "FIP001", calificaciones("IF001", "APTO", "IF002", "NO_APTO"), HOY);
		assertEquals("APTO", resultado("IF001"));
		assertEquals("NO_APTO", resultado("IF002"));
		assertEquals("APTO", resultado("IF003"));
	}

	@Test
	public void testFormadorExternoCalifica() {
		model.calificar(FE001, "FIP002", calificaciones("IF004", "NO_APTO"), HOY);
		assertEquals("NO_APTO", resultado("IF004"));
	}

	@Test
	public void testSePuedeCambiarUnaCalificacionDentroDelPlazo() {
		model.calificar(P001, "FIP001", calificaciones("IF003", "NO_APTO"), HOY);
		assertEquals("NO_APTO", resultado("IF003"));
	}

	@Test
	public void testLimitesDelPlazo() {
		// el mismo día del fin y el último día del plazo (fin + 15) sí
		assertDoesNotThrow(() -> model.calificar(P001, "FIP001", calificaciones("IF001", "APTO"), "2026-11-15"));
		assertDoesNotThrow(() -> model.calificar(P001, "FIP001", calificaciones("IF001", "NO_APTO"), "2026-11-30"));
		assertEquals("NO_APTO", resultado("IF001"));
	}

	// //////////////////////////////////////////////
	// Calificación: clases no válidas
	// //////////////////////////////////////////////

	@Test
	public void testAntesDelFinNoSeCalifica() {
		assertError("todavía no ha terminado",
				() -> model.calificar(P001, "FIP001", calificaciones("IF001", "APTO"), "2026-11-14"));
		assertEquals("PENDIENTE", resultado("IF001"));
	}

	@Test
	public void testPasadoElPlazoNoSeCalifica() {
		assertError("El plazo para calificar terminó el 2026-11-30",
				() -> model.calificar(P001, "FIP001", calificaciones("IF001", "APTO"), "2026-12-01"));
		assertEquals("PENDIENTE", resultado("IF001"));
	}

	@Test
	public void testConElActaCerradaNoSeCalifica() {
		assertError("se cerró el 2026-10-25",
				() -> model.calificar(P001, "FIP003", calificaciones("IF005", "NO_APTO"), "2026-10-26"));
		assertEquals("APTO", resultado("IF005"));
	}

	@Test
	public void testOtroResponsableNoCalifica() {
		assertError(SOLO_RESPONSABLE, () -> model.calificar(P002, "FIP001", calificaciones("IF001", "APTO"), HOY));
		assertError(SOLO_RESPONSABLE,
				() -> model.calificar(profesor("FE001", false), "FIP002", calificaciones("IF004", "APTO"), HOY));
		assertEquals("PENDIENTE", resultado("IF001"));
		assertEquals("PENDIENTE", resultado("IF004"));
	}

	@Test
	public void testCalificacionNoValida() {
		assertError("debe ser APTO o NO APTO",
				() -> model.calificar(P001, "FIP001", calificaciones("IF003", "PENDIENTE"), HOY));
		assertError("debe ser APTO o NO APTO",
				() -> model.calificar(P001, "FIP001", calificaciones("IF001", "apto"), HOY));
		Map<String, String> conNulo = new HashMap<>();
		conNulo.put("IF001", null);
		assertError("debe ser APTO o NO APTO", () -> model.calificar(P001, "FIP001", conNulo, HOY));
		assertEquals("APTO", resultado("IF003"));
	}

	@Test
	public void testSinCalificacionesNoSeGuardaNada() {
		assertError("No hay ninguna calificación", () -> model.calificar(P001, "FIP001", Map.of(), HOY));
		assertError("No hay ninguna calificación", () -> model.calificar(P001, "FIP001", null, HOY));
	}

	@Test
	public void testInscripcionDeOtraFipDeshaceTodo() {
		// IF001 se guardaría primero, pero IF006 es de la FIP004: no se guarda ninguna
		assertError("no es de la FIP FIP001",
				() -> model.calificar(P001, "FIP001", calificaciones("IF001", "APTO", "IF006", "APTO"), HOY));
		assertEquals("PENDIENTE", resultado("IF001"));
		assertEquals("PENDIENTE", resultado("IF006"));
	}

	// //////////////////////////////////////////////
	// Reglas para la vista
	// //////////////////////////////////////////////

	@Test
	public void testPuedeCalificar() {
		FipActaDisplayDTO fip001 = model.getFipDelResponsable(P001, "FIP001");
		assertFalse(ActaFipModel.puedeCalificar(fip001, "2026-11-14"));
		assertTrue(ActaFipModel.puedeCalificar(fip001, "2026-11-15"));
		assertTrue(ActaFipModel.puedeCalificar(fip001, "2026-11-30"));
		assertFalse(ActaFipModel.puedeCalificar(fip001, "2026-12-01"));
		assertFalse(ActaFipModel.puedeCalificar(model.getFipDelResponsable(P001, "FIP003"), "2026-10-26"));
		assertEquals("2026-11-30", ActaFipModel.finPlazoCalificacion(fip001));
	}

	// //////////////////////////////////////////////
	// Cierre automático
	// //////////////////////////////////////////////

	@Test
	public void testCerrarActasVencidasPasaPendientesANoApto() {
		// En el último día del plazo de FIP001/FIP004 (2026-11-30) todavía no vence ninguna
		assertEquals(0, model.cerrarActasVencidas("2026-11-30"));
		assertEquals("PENDIENTE", resultado("IF001"));

		// El día siguiente (2026-12-01) vencen FIP001 y FIP004 (fin 2026-11-15 + 15 = 2026-11-30);
		// FIP002 (fin 2026-11-20) sigue abierta
		assertEquals(2, model.cerrarActasVencidas("2026-12-01"));
		assertEquals("NO_APTO", resultado("IF001"));
		assertEquals("NO_APTO", resultado("IF002"));
		assertEquals("APTO", resultado("IF003"));
		assertEquals("NO_APTO", resultado("IF006"));
		assertEquals("PENDIENTE", resultado("IF004"));
		assertEquals("2026-11-30", model.getFipDelResponsable(P001, "FIP001").getFechaCierreActa());
	}
}
