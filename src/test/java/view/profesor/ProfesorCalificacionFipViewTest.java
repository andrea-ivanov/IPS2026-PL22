package view.profesor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import controller.profesor.ProfesorController;
import model.fip.ActaFipModelTest;
import model.profesor.ProfesorDTO;
import util.Database;
import util.RelojSistema;

/**
 * Pruebas de la pestaña "FIP" del profesor (HU 37150): el responsable selecciona su FIP, elige APTO o NO APTO para
 * cada asistente y guarda. Datos de ActaFipModelTest con la fecha del sistema fijada al 2026-11-20 (FIP001 terminó
 * el 2026-11-15 y se puede calificar hasta el 2026-11-30), para que no dependan del día en que se ejecuta.
 */
public class ProfesorCalificacionFipViewTest {
	private static final long ESPERA_MAXIMA_MS = 15000;
	private static final int COLUMNA_RESULTADO = 4;
	private static final int COLUMNA_SIN_CALIFICAR = 5;
	private static final LocalDate HOY = LocalDate.parse("2026-11-20");

	private static Database db = new Database("jdbc:sqlite:TestDB.db?foreign_keys=true");
	private ProfesorView view;

	@BeforeAll
	public static void botonesEnEspanol() {
		// Igual que MainController, para que los botones no dependan del idioma del sistema
		UIManager.put("OptionPane.yesButtonText", "Sí");
		UIManager.put("OptionPane.noButtonText", "No");
		UIManager.put("OptionPane.okButtonText", "Aceptar");
		UIManager.put("OptionPane.cancelButtonText", "Cancelar");
	}

	@BeforeEach
	public void setUp() throws Exception {
		db.createDatabase(false);
		ActaFipModelTest.loadCleanDatabase(db);
		RelojSistema.getInstance().fijarFecha(HOY);
		abrir(profesor("P001", false));
	}

	@AfterEach
	public void tearDown() throws Exception {
		SwingUtilities.invokeAndWait(() -> view.getFrame().dispose());
		RelojSistema.getInstance().restablecerFechaReal();
	}

	// //////////////////////////////////////////////
	// Consulta
	// //////////////////////////////////////////////

	/** El profesor solo ve las FIP de las que es responsable */
	@Test
	public void testSoloSusFips() {
		assertTrue(fila("FIP001") >= 0);
		assertTrue(fila("FIP003") >= 0);
		assertEquals(-1, fila("FIP002"));
		assertEquals(-1, fila("FIP004"));
	}

	/** Dentro del plazo salen sus asistentes y el resultado se puede elegir */
	@Test
	public void testSeleccionarFipDentroDePlazo() throws Exception {
		seleccionar("FIP001");
		JTable asistentes = view.getTabAsistentesFip();
		assertEquals(3, asistentes.getRowCount());
		assertEquals("IF001", asistentes.getValueAt(0, 0));
		assertEquals("PENDIENTE", asistentes.getValueAt(0, COLUMNA_RESULTADO));
		assertEquals("APTO", asistentes.getValueAt(2, COLUMNA_RESULTADO));
		assertTrue(asistentes.isCellEditable(0, COLUMNA_RESULTADO));
		assertFalse(asistentes.isCellEditable(0, 0));
		assertTrue(view.getBtnGuardarCalificacionesFip().isEnabled());
		assertTrue(view.getLblEstadoFip().getText().contains("hasta el 2026-11-30"), view.getLblEstadoFip().getText());
	}

	/** Con el acta cerrada es de solo lectura */
	@Test
	public void testActaCerradaSoloLectura() throws Exception {
		seleccionar("FIP003");
		assertFalse(view.getTabAsistentesFip().isCellEditable(0, COLUMNA_RESULTADO));
		assertFalse(view.getBtnGuardarCalificacionesFip().isEnabled());
		assertEquals("Acta CERRADA el 2026-10-25: solo lectura", view.getLblEstadoFip().getText());
	}

	/** Antes del fin de la FIP no se califica */
	@Test
	public void testAntesDelFinNoEditable() throws Exception {
		RelojSistema.getInstance().fijarFecha(LocalDate.parse("2026-11-14"));
		SwingUtilities.invokeAndWait(() -> view.getFrame().dispose());
		abrir(profesor("P001", false));
		seleccionar("FIP001");
		assertFalse(view.getTabAsistentesFip().isCellEditable(0, COLUMNA_RESULTADO));
		assertFalse(view.getBtnGuardarCalificacionesFip().isEnabled());
		assertTrue(view.getLblEstadoFip().getText().contains("todavía no se puede calificar"),
				view.getLblEstadoFip().getText());
	}

	/** El formador externo solo tiene la pestaña de FIP y ve las suyas */
	@Test
	public void testFormadorExternoSoloVeSusFips() throws Exception {
		SwingUtilities.invokeAndWait(() -> view.getFrame().dispose());
		abrir(profesor("FE001", true));
		assertEquals(1, view.getTabs().getTabCount());
		assertEquals("  FIP  ", view.getTabs().getTitleAt(0));
		assertEquals(1, view.getTabFips().getRowCount());
		assertEquals("FIP002", view.getTabFips().getValueAt(0, 0));
	}

	// //////////////////////////////////////////////
	// Calificación
	// //////////////////////////////////////////////

	/** Se eligen APTO y NO APTO, se guardan y se actualiza el recuento de sin calificar */
	@Test
	public void testGuardarCalificaciones() throws Exception {
		seleccionar("FIP001");
		SwingUtilities.invokeAndWait(() -> {
			view.getTabAsistentesFip().setValueAt("APTO", 0, COLUMNA_RESULTADO);
			view.getTabAsistentesFip().setValueAt("NO APTO", 1, COLUMNA_RESULTADO);
		});
		List<String> dialogos = pulsarYResponder(view.getBtnGuardarCalificacionesFip(), "Aceptar");

		assertEquals(List.of("Guardar calificaciones"), dialogos);
		assertEquals("APTO", resultado("IF001"));
		assertEquals("NO_APTO", resultado("IF002"));
		assertEquals("APTO", resultado("IF003"));
		assertEquals(0, view.getTabFips().getValueAt(fila("FIP001"), COLUMNA_SIN_CALIFICAR));
		assertEquals("NO APTO", view.getTabAsistentesFip().getValueAt(1, COLUMNA_RESULTADO));
	}

	/** Sin cambios se avisa y no se guarda nada */
	@Test
	public void testGuardarSinCambios() throws Exception {
		seleccionar("FIP001");
		List<String> dialogos = pulsarYResponder(view.getBtnGuardarCalificacionesFip(), "Aceptar");

		assertEquals(List.of("Guardar calificaciones"), dialogos);
		assertEquals("PENDIENTE", resultado("IF001"));
		assertEquals("PENDIENTE", resultado("IF002"));
	}

	// //////////////////////////////////////////////
	// Auxiliares
	// //////////////////////////////////////////////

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

	private int fila(String fipId) {
		JTable tabla = view.getTabFips();
		for (int i = 0; i < tabla.getRowCount(); i++) {
			if (fipId.equals(tabla.getValueAt(i, 0))) {
				return i;
			}
		}
		return -1;
	}

	private void seleccionar(String fipId) throws Exception {
		int fila = fila(fipId);
		assertTrue(fila >= 0, "No está " + fipId);
		SwingUtilities.invokeAndWait(() -> view.getTabFips().setRowSelectionInterval(fila, fila));
	}

	/**
	 * Pulsa el botón y responde los diálogos que abre, en orden, pulsando el botón de cada uno.
	 * @return los títulos de los diálogos que se han abierto
	 */
	private List<String> pulsarYResponder(JButton boton, String... botones) throws Exception {
		List<String> titulos = Collections.synchronizedList(new ArrayList<>());
		Thread respondedor = new Thread(() -> responder(titulos, botones));
		respondedor.setDaemon(true);
		respondedor.start();
		// doClick vuelve cuando se han cerrado todos los diálogos modales que abre
		SwingUtilities.invokeAndWait(boton::doClick);
		respondedor.join(ESPERA_MAXIMA_MS);
		return new ArrayList<>(titulos);
	}

	private void responder(List<String> titulos, String[] botones) {
		Set<Window> atendidos = Collections.newSetFromMap(new IdentityHashMap<>());
		long limite = System.currentTimeMillis() + ESPERA_MAXIMA_MS;
		int i = 0;
		while (i < botones.length && System.currentTimeMillis() < limite) {
			JDialog dialogo = dialogoNuevo(atendidos);
			if (dialogo == null) {
				dormir(100);
				continue;
			}
			atendidos.add(dialogo);
			dormir(150);
			String texto = botones[i++];
			titulos.add(dialogo.getTitle());
			try {
				SwingUtilities.invokeAndWait(() -> {
					JButton b = buscarBoton(dialogo.getContentPane(), texto);
					assertNotNull(b, "El diálogo " + dialogo.getTitle() + " no tiene el botón " + texto);
					b.doClick();
				});
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private static JDialog dialogoNuevo(Set<Window> atendidos) {
		for (Window w : Window.getWindows()) {
			if (w instanceof JDialog && w.isShowing() && !atendidos.contains(w)) {
				return (JDialog) w;
			}
		}
		return null;
	}

	private static JButton buscarBoton(Container contenedor, String texto) {
		for (Component c : contenedor.getComponents()) {
			if (c instanceof JButton && texto.equals(((JButton) c).getText())) {
				return (JButton) c;
			}
			if (c instanceof Container) {
				JButton encontrado = buscarBoton((Container) c, texto);
				if (encontrado != null) {
					return encontrado;
				}
			}
		}
		return null;
	}

	private static void dormir(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private static String resultado(String inscripcionId) {
		return db.executeQueryArray("SELECT resultado FROM InscripcionFip WHERE inscripcionId = ?", inscripcionId)
				.get(0)[0].toString();
	}
}
