package repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.fip.FipAsistenteDisplayDTO;
import model.fixtures.BaseModelTest;

/**
 * Pruebas de la consulta de las FIP de un profesor asistente (HU 37151). Añade sus FIP a la carga limpia de
 * BaseModelTest (profesores '1' y '2', alumnos '1' y '2').
 * La consulta devuelve el resultado real aunque el acta esté abierta: ocultarlo es una regla del modelo.
 */
class InscripcionFipRepositoryTest extends BaseModelTest {
	private InscripcionFipRepository repository;

	@BeforeEach
	void insertarFips() {
		db.executeBatch(new String[] {
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin, fechaCierreActa) "
						+ "VALUES ('FIP001','Excel','1','2026-09-01','2026-09-10','2026-09-20','2026-09-25')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP002','Moodle','1','2026-10-01','2026-11-01','2026-11-15')",
				"INSERT INTO InscripcionFip VALUES ('IF00001','FIP001',NULL,'2','2026-09-02','APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF00002','FIP002',NULL,'2','2026-10-02','NO_APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF00003','FIP002','2',NULL,'2026-10-02','APTO')",
		});
		repository = new InscripcionFipRepository(db);
	}

	@Test
	void devuelveLasFipsDelProfesorConElResultadoSinOcultar() {
		List<FipAsistenteDisplayDTO> fips = repository.findFipsByProfesorAsistente("2");
		// la que empieza más tarde primero; la inscripción del alumno '2' (mismo id) no cuenta
		assertEquals(List.of("FIP002", "FIP001"), fips.stream().map(FipAsistenteDisplayDTO::getFipId).toList());
		assertEquals("NO_APTO", fips.get(0).getResultado());
		assertNull(fips.get(0).getFechaCierreActa());
		assertEquals("APTO", fips.get(1).getResultado());
		assertEquals("2026-09-25", fips.get(1).getFechaCierreActa());
	}

	@Test
	void sinInscripcionesNoDevuelveNada() {
		assertEquals(List.of(), repository.findFipsByProfesorAsistente("1"));
	}
}
