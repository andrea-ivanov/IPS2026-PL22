package model.fip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.fixtures.BaseModelTest;
import model.profesor.ProfesorDTO;
import util.exception.ValidationException;

/**
 * Pruebas de la HU 37151: el profesor consulta las FIP en las que está inscrito como asistente. Ve todas (pasadas, en
 * curso y futuras) y su resultado solo cuando el acta está cerrada; antes, PENDIENTE.
 * Añade sus FIP a la carga limpia de BaseModelTest (profesores '1' y '2', alumnos '1' y '2'):
 * - FIP001 (resp. '1') acta cerrada: profesor '2' APTO, alumno '1' NO_APTO
 * - FIP002 (resp. '1') acta cerrada: profesor '2' NO_APTO
 * - FIP003 (resp. '1') acta abierta y ya calificado: profesor '2' NO_APTO
 * - FIP004 (resp. '1') futura: profesor '2' PENDIENTE
 * - FIP005 (resp. '2') acta cerrada: profesor '1' APTO
 * - FIP006 (formador externo '2', mismo id que el profesor '2'), sin asistentes
 */
class FipsProfesorAsistenteTest extends BaseModelTest {
	private InscripcionFIPModel model;

	@BeforeEach
	void insertarFips() {
		db.executeBatch(new String[] {
				"INSERT INTO FormadorExterno VALUES ('2','Elena','Vega','elena@formacion.es')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin, fechaCierreActa) "
						+ "VALUES ('FIP001','Excel','1','2026-09-01','2026-09-10','2026-09-20','2026-09-25')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin, fechaCierreActa) "
						+ "VALUES ('FIP002','Word','1','2026-09-01','2026-10-01','2026-10-10','2026-10-20')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP003','Moodle','1','2026-10-01','2026-11-01','2026-11-15')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP004','Git','1','2026-11-01','2026-12-10','2026-12-20')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin, fechaCierreActa) "
						+ "VALUES ('FIP005','Python','2','2026-09-01','2026-09-10','2026-09-20','2026-09-30')",
				"INSERT INTO Fip (fipId, nombre, formadorExternoId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP006','Ciberseguridad','2','2026-09-01','2026-09-10','2026-09-20')",
				"INSERT INTO InscripcionFip VALUES ('IF00001','FIP001',NULL,'2','2026-09-02','APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF00002','FIP001','1',NULL,'2026-09-02','NO_APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF00003','FIP002',NULL,'2','2026-09-03','NO_APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF00004','FIP003',NULL,'2','2026-10-02','NO_APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF00005','FIP004',NULL,'2','2026-11-02','PENDIENTE')",
				"INSERT INTO InscripcionFip VALUES ('IF00006','FIP005',NULL,'1','2026-09-02','APTO')",
		});
		model = new InscripcionFIPModel(db);
	}

	@Test
	void listaTodasSusFipsDeLaQueEmpiezaMasTardeALaQueEmpezoAntes() {
		List<FipAsistenteDisplayDTO> fips = model.getFipsProfesorAsistente(profesor("2", false));
		// la futura (FIP004) también; no salen la que imparte (FIP005) ni las del formador con su mismo id (FIP006)
		assertEquals(List.of("FIP004", "FIP003", "FIP002", "FIP001"), ids(fips));
		FipAsistenteDisplayDTO fip001 = fips.get(3);
		assertEquals("Excel", fip001.getNombre());
		assertEquals("2026-09-10", fip001.getFechaInicio());
		assertEquals("2026-09-20", fip001.getFechaFin());
	}

	@Test
	void conElActaCerradaVeSuResultado() {
		List<FipAsistenteDisplayDTO> fips = model.getFipsProfesorAsistente(profesor("2", false));
		assertEquals("APTO", resultado(fips, "FIP001"));
		assertEquals("NO_APTO", resultado(fips, "FIP002"));
	}

	/** El caso que importa: el responsable ya le ha calificado, pero aún lo puede cambiar porque el acta está abierta */
	@Test
	void conElActaAbiertaVePendienteAunqueYaEsteCalificado() {
		List<FipAsistenteDisplayDTO> fips = model.getFipsProfesorAsistente(profesor("2", false));
		assertEquals("PENDIENTE", resultado(fips, "FIP003"));
		assertEquals("PENDIENTE", resultado(fips, "FIP004"));
	}

	@Test
	void soloVeLasFipsEnLasQueEstaInscrito() {
		assertEquals(List.of("FIP005"), ids(model.getFipsProfesorAsistente(profesor("1", false))));
	}

	@Test
	void sinInscripcionesLaListaEstaVacia() {
		db.executeBatch(new String[] { "DELETE FROM InscripcionFip WHERE profesorId = '1'" });
		assertTrue(model.getFipsProfesorAsistente(profesor("1", false)).isEmpty());
	}

	/** El formador externo '2' tiene el mismo id que el profesor '2': no debe ver sus FIP */
	@Test
	void unFormadorExternoNoTieneFipsComoAsistente() {
		assertTrue(model.getFipsProfesorAsistente(profesor("2", true)).isEmpty());
	}

	@Test
	void sinProfesorNoSePuedeConsultar() {
		assertThrows(ValidationException.class, () -> model.getFipsProfesorAsistente(null));
		assertThrows(ValidationException.class, () -> model.getFipsProfesorAsistente(profesor(null, false)));
		assertThrows(ValidationException.class, () -> model.getFipsProfesorAsistente(profesor("  ", false)));
	}

	private static ProfesorDTO profesor(String id, boolean esExterno) {
		ProfesorDTO p = new ProfesorDTO(id, "Nombre", "Apellidos");
		p.setEsExterno(esExterno);
		return p;
	}

	private static List<String> ids(List<FipAsistenteDisplayDTO> fips) {
		return fips.stream().map(FipAsistenteDisplayDTO::getFipId).toList();
	}

	private static String resultado(List<FipAsistenteDisplayDTO> fips, String fipId) {
		return fips.stream().filter(f -> f.getFipId().equals(fipId)).findFirst().orElseThrow().getResultado();
	}
}
