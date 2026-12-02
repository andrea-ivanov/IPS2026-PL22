package repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.fip.FipActaDisplayDTO;
import model.fixtures.BaseModelTest;

/**
 * Pruebas de las consultas de la calificación de FIP (HU 37150). Añade sus FIP a la carga limpia de BaseModelTest
 * (profesores '1' y '2', alumnos '1' y '2'). El formador externo tiene a propósito el mismo id que el profesor '1'
 * para comprobar que se filtra por la columna del responsable y no por el formato del id.
 */
class ActaFipRepositoryTest extends BaseModelTest {
	private static final String PENDIENTE = "PENDIENTE";
	private ActaFipRepository repository;

	@BeforeEach
	void insertarFips() {
		db.executeBatch(new String[] {
				"INSERT INTO FormadorExterno VALUES ('1','Elena','Vega','elena@formacion.es')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP001','Excel','1','2026-10-01','2026-10-10','2026-10-20')",
				"INSERT INTO Fip (fipId, nombre, profesorId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP002','Word','1','2026-10-01','2026-11-10','2026-11-20')",
				"INSERT INTO Fip (fipId, nombre, formadorExternoId, fechaCreacion, fechaInicio, fechaFin) "
						+ "VALUES ('FIP003','Ciberseguridad','1','2026-10-01','2026-10-10','2026-10-20')",
				"INSERT INTO InscripcionFip VALUES ('IF00001','FIP001','1',NULL,'2026-10-02','PENDIENTE')",
				"INSERT INTO InscripcionFip VALUES ('IF00002','FIP001',NULL,'2','2026-10-03','APTO')",
				"INSERT INTO InscripcionFip VALUES ('IF00003','FIP003','2',NULL,'2026-10-03','PENDIENTE')",
		});
		repository = new ActaFipRepository(db);
	}

	@Test
	void lasFipsDelProfesorNoIncluyenLasDelFormadorConElMismoId() {
		List<FipActaDisplayDTO> fips = repository.findFipsDelResponsable("1", false, PENDIENTE);
		// la que termina más tarde primero
		assertEquals(List.of("FIP002", "FIP001"), fips.stream().map(FipActaDisplayDTO::getFipId).toList());
		assertEquals(2, fips.get(1).getAsistentes());
		assertEquals(1, fips.get(1).getPendientes());
		assertEquals(0, fips.get(0).getAsistentes());
	}

	@Test
	void lasFipsDelFormadorExternoSonSoloLasSuyas() {
		List<FipActaDisplayDTO> fips = repository.findFipsDelResponsable("1", true, PENDIENTE);
		assertEquals(List.of("FIP003"), fips.stream().map(FipActaDisplayDTO::getFipId).toList());
	}

	@Test
	void unaFipDeOtroResponsableNoSeEncuentra() {
		assertNotNull(repository.findFipDelResponsable("FIP001", "1", false, PENDIENTE));
		assertNull(repository.findFipDelResponsable("FIP001", "2", false, PENDIENTE));
		assertNull(repository.findFipDelResponsable("FIP001", "1", true, PENDIENTE));
		assertNull(repository.findFipDelResponsable("NOEXISTE", "1", false, PENDIENTE));
	}

	@Test
	void soloSeActualizaLaInscripcionSiEsDeEsaFip() {
		int cambiadas = db.enTransaccion(conn -> repository.actualizarResultado(conn, "FIP001", "IF00001", "APTO")
				+ repository.actualizarResultado(conn, "FIP001", "IF00003", "APTO"));
		assertEquals(1, cambiadas);
		assertEquals("APTO", resultado("IF00001"));
		assertEquals(PENDIENTE, resultado("IF00003"));
	}

	private String resultado(String inscripcionId) {
		return db.executeQueryArray("SELECT resultado FROM InscripcionFip WHERE inscripcionId = ?", inscripcionId)
				.get(0)[0].toString();
	}
}
