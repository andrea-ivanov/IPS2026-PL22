package controller.login;

import view.login.MainView;
import view.admin.AdminOfertaView;
import view.estudiante.EstudianteView;
import view.secretario.SecretarioView; // Tu vista de secretario
import view.profesor.ProfesorView;
import view.revisor.RevisorView;
import java.awt.BorderLayout;
import java.awt.EventQueue;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import controller.admin.AdminOfertaController;
import controller.estudiante.EstudianteController;
import controller.secretario.SecretarioController;
import controller.profesor.ProfesorController;
import controller.revisor.RevisorController;
import model.alumno.AlumnoModel;
import model.fip.FormadorExternoModel;
import model.profesor.ProfesorDTO;
import model.acta.ActaModel;
import model.fip.ActaFipModel;
import model.gestionmatricula.GestionMatriculaModel;
import model.grado.GradoModel;
import model.microcredencial.ActaMicrocredencialModel;
import model.microcredencial.MicrocredencialModel;
import util.ComboBuscable;
import util.Database;
import util.RelojSistema;
import util.SwingUtil;

public class MainController {
    private MainView view;
    private final Database db;

    public MainController(MainView view, Database db) {
        this.view = view;
        this.db = db;
        this.initView();
    }

    public void initController() {
        // Asegurar que todos los diálogos Swing muestren los botones en español en
        // cualquier SO
        UIManager.put("OptionPane.yesButtonText", "Sí");
        UIManager.put("OptionPane.noButtonText", "No");
        UIManager.put("OptionPane.okButtonText", "Aceptar");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");

        actualizarIndicadorFecha();
        actualizarEstadosPorFecha();
        cargarProfesores();
        cargarAlumnos();

        view.getCbRoles().addActionListener(e -> actualizarVisibilidadUsuario());
        actualizarVisibilidadUsuario();

        view.getBtnAcceder().addActionListener(e -> SwingUtil.exceptionWrapper(this::gestionarAcceso));
        view.getBtnRecargarBD().addActionListener(e -> SwingUtil.exceptionWrapper(this::recargarBaseDatos));
        view.getBtnCambiarFecha().addActionListener(e -> SwingUtil.exceptionWrapper(this::cambiarFechaSistema));
    }

    /**
     * Lo que el sistema actualiza solo segun la fecha actual: se hace al arrancar,
     * al recargar la BD y al cambiar la fecha simulada del sistema.
     */
    private void actualizarEstadosPorFecha() {
        String hoy = RelojSistema.getInstance().hoyIso();
        // HU 36455: al empezar el año, los grados en extinción, los pendientes de renovación sin dictamen y los
        // que no tienen matrículas pagadas pasan a EXTINTO y se cancelan sus matrículas del año. Va antes que el
        // ciclo de vida, para que este no active las matrículas que se cancelan
        SwingUtil.exceptionWrapper(() -> new GradoModel(db).extinguirGradosAlIniciarAnio(hoy));
        // HU 35229: el sistema mantiene al día el estado de las matrículas en cada
        // arranque,
        // antes de abrir cualquier vista (PAGADA -> ACTIVA al iniciar el año, ACTIVA ->
        // FINALIZADA al terminarlo)
        SwingUtil.exceptionWrapper(() -> new GestionMatriculaModel(db).actualizarCicloVida(hoy));
        // HU 35239: las actas abiertas cuya convocatoria ya ha terminado las cierra el
        // sistema
        // (cierreAutomatico = 1); secretaria las consulta como avisos en su vista
        SwingUtil.exceptionWrapper(() -> new ActaModel(db).cerrarActasVencidas(hoy));
        // HU 36410: el sistema cancela automáticamente por baja demanda las microcredenciales
        // que no alcancen el 10% de plazas pagadas el día antes de cerrar su periodo de matriculación
        SwingUtil.exceptionWrapper(() -> new MicrocredencialModel(db).cancelarPorBajaDemanda(hoy));
        // HU 36459: el sistema cierra las actas de microcredenciales que el profesor no cerró en los 15 días
        // siguientes al fin de la impartición. Va después de la baja demanda, que cancela antes las inscripciones
        // sin pagar
        SwingUtil.exceptionWrapper(() -> new ActaMicrocredencialModel(db).cerrarActasVencidas(hoy));
        // HU 37150 / HU 36967 / HU 37151: el sistema cierra automáticamente (cierreAutomatico = 1) las actas de FIP
        // cuyo plazo de 15 días tras fechaFin ya ha vencido, haciendo visibles los resultados a los asistentes
        SwingUtil.exceptionWrapper(() -> new ActaFipModel(db).cerrarActasVencidas(hoy));
    }

    private void actualizarIndicadorFecha() {
        RelojSistema reloj = RelojSistema.getInstance();
        view.actualizarFechaSistema(reloj.hoyIso(), reloj.esSimulada());
    }

    private void cambiarFechaSistema() {
        RelojSistema reloj = RelojSistema.getInstance();
        JTextField txtFecha = new JTextField(reloj.hoyIso(), 14);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(new JLabel("Introduce la fecha del sistema (AAAA-MM-DD):"), BorderLayout.NORTH);
        panel.add(txtFecha, BorderLayout.CENTER);

        Object[] opciones = { "Aplicar fecha", "Usar fecha real (hoy)", "Cancelar" };
        int res = JOptionPane.showOptionDialog(view.getFrame(), panel, "Cambiar fecha del sistema",
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);

        if (res == 0) {
            String texto = txtFecha.getText() != null ? txtFecha.getText().trim() : "";
            LocalDate nuevaFecha;
            try {
                nuevaFecha = LocalDate.parse(texto);
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(view.getFrame(),
                        "Formato de fecha no válido. Use AAAA-MM-DD (por ejemplo, 2026-09-15).",
                        "Fecha inválida", JOptionPane.WARNING_MESSAGE);
                return;
            }
            reloj.fijarFecha(nuevaFecha);
            actualizarIndicadorFecha();
            actualizarEstadosPorFecha();
            JOptionPane.showMessageDialog(view.getFrame(),
                    "Fecha del sistema fijada en " + reloj.hoyIso()
                            + ".\nSe han actualizado los estados automáticos según la nueva fecha.",
                    "Fecha actualizada", JOptionPane.INFORMATION_MESSAGE);
        } else if (res == 1) {
            reloj.restablecerFechaReal();
            actualizarIndicadorFecha();
            actualizarEstadosPorFecha();
            JOptionPane.showMessageDialog(view.getFrame(),
                    "Se ha restablecido la fecha real del equipo (" + reloj.hoyIso() + ").",
                    "Fecha restablecida", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * La BD es persistente: data.sql solo se carga sola si la BD no tiene tablas.
     * Este boton la borra y la vuelve a cargar desde schema.sql y data.sql (se
     * pierden los cambios hechos en la aplicacion)
     */
    private void recargarBaseDatos() {
        int confirm = JOptionPane.showConfirmDialog(view.getFrame(),
                "¿Seguro que quieres recargar la base de datos desde schema.sql y data.sql?\n"
                        + "Se perderán todos los cambios hechos en la aplicación.",
                "Recargar base de datos", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION)
            return;

        db.createDatabase(false);
        db.loadDatabase();
        actualizarEstadosPorFecha();
        cargarProfesores();
        cargarAlumnos();
        JOptionPane.showMessageDialog(view.getFrame(), "Base de datos recargada correctamente.", "Éxito",
                JOptionPane.INFORMATION_MESSAGE);
    }

    /** Profesores de plantilla y formadores externos (HU 37166), estos marcados con «(externo)» */
    private void cargarProfesores() {
        FormadorExternoModel formadorExternoModel = new FormadorExternoModel(db);
        view.getCbProfesores().setModel(
                new DefaultComboBoxModel<>(formadorExternoModel.getDocentesFip().toArray(new ProfesorDTO[0])));
        // se puede escribir parte del nombre, apellidos o id para buscar el profesor
        // (como el combo de alumnos)
        ComboBuscable.hacerBuscable(view.getCbProfesores());
    }

    private void cargarAlumnos() {
        AlumnoModel alumnoModel = new AlumnoModel(db);
        view.getCbAlumnos().setModel(SwingUtil.getComboModelFromList(alumnoModel.getListaAlumnos()));
        // se puede escribir parte del nombre, apellidos o UO para buscar el alumno
        // (como el combo de profesores)
        ComboBuscable.hacerBuscable(view.getCbAlumnos());
    }

    /**
     * Solo se ve la fila del usuario que corresponde al rol: el profesor o el
     * alumno
     */
    private void actualizarVisibilidadUsuario() {
        Object rol = view.getCbRoles().getSelectedItem();
        view.getPanelProfesor().setVisible("Profesor".equals(rol));
        view.getPanelAlumno().setVisible("Estudiante".equals(rol));
        view.getFrame().revalidate();
        view.getFrame().repaint();
    }

    private void gestionarAcceso() {
        String rolSeleccionado = (String) view.getCbRoles().getSelectedItem();
        if (rolSeleccionado == null)
            return;

        switch (rolSeleccionado) {
            case "Administrador":
                abrirVistaAdministrador();
                break;
            case "Secretario":
                abrirVistaSecretario();
                break;
            case "Profesor":
                abrirVistaProfesor();
                break;
            case "Estudiante":
                abrirVistaEstudiante();
                break;
            case "Revisor externo":
                abrirVistaRevisor();
                break;
        }
    }

    private void abrirVistaEstudiante() {
        // lo escrito tiene que corresponder a un único alumno de la lista
        Object itemSeleccionado = ComboBuscable.getSeleccion(view.getCbAlumnos());
        if (itemSeleccionado == null) {
            JOptionPane.showMessageDialog(view.getFrame(),
                    "Escriba o seleccione un alumno de la lista (si hay varios que coinciden, elija uno).",
                    "Seleccione un alumno", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String uo = null;
        String nombre = null;
        if (itemSeleccionado != null) {
            String itemStr = itemSeleccionado.toString().trim();
            if (itemStr.contains(" - ")) {
                String[] parts = itemStr.split(" - ", 2);
                uo = parts[0].trim();
                nombre = parts[1].trim();
            } else {
                uo = itemStr;
            }
        }
        EstudianteView estudianteView = new EstudianteView();
        EstudianteController estudianteController = new EstudianteController(estudianteView, db, uo, nombre, () -> {
            view.getFrame().setLocationRelativeTo(null);
            view.getFrame().setVisible(true);
        });
        estudianteController.initController();
        view.getFrame().setVisible(false);
    }

    private void abrirVistaAdministrador() {
        AdminOfertaView adminView = new AdminOfertaView();
        AdminOfertaController adminController = new AdminOfertaController(adminView, db);
        adminController.setOnVolverInicio(() -> view.getFrame().setVisible(true));
        adminController.initController();
        view.getFrame().setVisible(false);
    }

    private void abrirVistaSecretario() {
        SecretarioView secView = new SecretarioView();
        SecretarioController secController = new SecretarioController(secView, db);
        secController.setOnVolverInicio(() -> view.getFrame().setVisible(true));
        secController.initController();
        view.getFrame().setVisible(false);
    }

    private void abrirVistaProfesor() {
        // lo escrito tiene que corresponder a un único profesor de la lista
        ProfesorDTO profesor = ComboBuscable.getSeleccion(view.getCbProfesores());
        if (profesor == null) {
            JOptionPane.showMessageDialog(view.getFrame(),
                    "Escriba o seleccione un profesor de la lista (si hay varios que coinciden, elija uno).",
                    "Seleccione un profesor", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ProfesorView profView = new ProfesorView();
        ProfesorController profController = new ProfesorController(profView, db, profesor);
        profController.setOnVolverInicio(() -> view.getFrame().setVisible(true));
        profController.initController();
        view.getFrame().setVisible(false);
    }

    private void abrirVistaRevisor() {
        RevisorView revisorView = new RevisorView();
        RevisorController revisorController = new RevisorController(revisorView, db);
        revisorController.setOnVolverInicio(() -> view.getFrame().setVisible(true));
        revisorController.initController();
        view.getFrame().setVisible(false);
    }

    private void initView() {
        view.getFrame().setLocationRelativeTo(null);
        view.getFrame().setVisible(true);
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    Database db = new Database();
                    MainView vistaPrincipal = new MainView();
                    MainController controladorPrincipal = new MainController(vistaPrincipal, db);
                    controladorPrincipal.initController();
                } catch (Exception e) {
                    e.printStackTrace();
                }
                ;
            }
        });
    }
}