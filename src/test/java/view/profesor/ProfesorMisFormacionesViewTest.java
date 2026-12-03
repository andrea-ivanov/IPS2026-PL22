package view.profesor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import controller.profesor.ProfesorController;
import model.fip.ActaFipModelTest;
import model.profesor.ProfesorDTO;
import util.Database;
import util.RelojSistema;

/**
 * Pruebas de la pestaña "Mis formaciones" del profesor (HU 37151): FIP en las que está inscrito como asistente con el
 * resultado que puede ver. Datos de ActaFipModelTest más dos cambios para el profesor P002:
 * - IF002 (FIP001, acta abierta) ya calificada NO_APTO: tiene que ver PENDIENTE
 * - IF007 nueva en FIP003 (acta cerrada) con APTO: tiene que ver APTO
 */
public class ProfesorMisFormacionesViewTest {
	private static final int COLUMNA_RESULTADO = 4;
	private static final String PESTANA = "  Mis formaciones  ";

	private static Database db = new Database("jdbc:sqlite:TestDB.db?foreign_keys=true");
	private ProfesorView view;

	@BeforeEach
	public void setUp() {
		db.createDatabase(false);
		ActaFipModelTest.loadCleanDatabase(db);
		db.executeBatch(new String[] {
				"UPDATE InscripcionFip SET resultado = 'NO_APTO' WHERE inscripcionId = 'IF002'",
				"INSERT INTO InscripcionFip VALUES ('IF007','FIP003',NULL,'P002','2026-09-06','APTO')",
		});
		RelojSistema.getInstance().fijarFecha(LocalDate.parse("2026-11-20"));
	}

	@AfterEach
	public void tearDown() throws Exception {
		SwingUtilities.invokeAndWait(() -> view.getFrame().dispose());
		RelojSistema.getInstance().restablecerFechaReal();
	}

	@Test
	public void testVeSusFipsConElResultadoPublicado() throws Exception {
		abrir(profesor("P002", false));
		JTable tabla = view.getTabMisFormaciones();
		assertEquals(2, tabla.getRowCount());
		// de la que empieza más tarde a la que empezó antes
		assertEquals("FIP001", tabla.getValueAt(0, 0));
		assertEquals("Excel", tabla.getValueAt(0, 1));
		assertEquals("2026-11-10", tabla.getValueAt(0, 2));
		assertEquals("2026-11-15", tabla.getValueAt(0, 3));
		assertEquals("PENDIENTE", tabla.getValueAt(0, COLUMNA_RESULTADO));
		assertEquals("FIP003", tabla.getValueAt(1, 0));
		assertEquals("APTO", tabla.getValueAt(1, COLUMNA_RESULTADO));
		assertFalse(tabla.isCellEditable(0, COLUMNA_RESULTADO));
	}

	@Test
	public void testNoApto() throws Exception {
		db.executeBatch(new String[] { "UPDATE InscripcionFip SET resultado = 'NO_APTO' WHERE inscripcionId = 'IF007'" });
		abrir(profesor("P002", false));
		assertEquals("NO APTO", view.getTabMisFormaciones().getValueAt(1, COLUMNA_RESULTADO));
	}

	@Test
	public void testSinInscripciones() throws Exception {
		abrir(profesor("P001", false));
		assertEquals(0, view.getTabMisFormaciones().getRowCount());
		assertEquals("No estás inscrito en ninguna FIP", view.getLblEstadoMisFormaciones().getText());
	}

	@Test
	public void testFormadorExternoNoTieneLaPestana() throws Exception {
		abrir(profesor("FE001", true));
		assertEquals(-1, view.getTabs().indexOfTab(PESTANA));
	}

	@Test
	public void testProfesorTieneLaPestana() throws Exception {
		abrir(profesor("P002", false));
		assertTrue(view.getTabs().indexOfTab(PESTANA) >= 0);
	}

	private void abrir(ProfesorDTO profesor) throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			view = new ProfesorView();
			new ProfesorController(view, db, profesor).initController();
		});
	}

	private static ProfesorDTO profesor(String id, boolean esExterno) {
		ProfesorDTO p = new ProfesorDTO(id, "Nombre", "Apellidos");
		p.setEsExterno(esExterno);
		return p;
	}
}
