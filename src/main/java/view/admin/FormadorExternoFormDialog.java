package view.admin;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import view.comun.Estilo;

/**
 * Formulario modal "Crear formador externo" (HU 37166), que se abre desde "Crear FIP": nombre, apellidos y correo
 * electrónico, sin DNI.
 */
public class FormadorExternoFormDialog {
    private JDialog dialog;
    private JTextField txtNombre;
    private JTextField txtApellidos;
    private JTextField txtEmail;
    private JButton btnCrear;
    private JButton btnCancelar;

    public FormadorExternoFormDialog(Window owner) {
        dialog = new JDialog(owner, "Crear formador externo", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        formPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        formPanel.add(new JLabel("Nombre:"));
        txtNombre = new JTextField(20);
        formPanel.add(txtNombre);

        formPanel.add(new JLabel("Apellidos:"));
        txtApellidos = new JTextField(20);
        formPanel.add(txtApellidos);

        formPanel.add(new JLabel("Correo electrónico:"));
        txtEmail = new JTextField(20);
        formPanel.add(txtEmail);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btnCrear = Estilo.botonPrimario("Crear");
        btnCancelar = Estilo.botonSecundario("Cancelar");
        btnCancelar.addActionListener(e -> cerrar());
        btnPanel.add(btnCrear);
        btnPanel.add(btnCancelar);

        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(btnPanel, BorderLayout.SOUTH);
        Estilo.estilizarFormulario(dialog, formPanel, btnPanel);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    public void mostrar() {
        dialog.setVisible(true);
    }

    public void cerrar() {
        dialog.dispose();
    }

    public JDialog getDialog() {
        return dialog;
    }

    public JTextField getTxtNombre() {
        return txtNombre;
    }

    public JTextField getTxtApellidos() {
        return txtApellidos;
    }

    public JTextField getTxtEmail() {
        return txtEmail;
    }

    public JButton getBtnCrear() {
        return btnCrear;
    }
}
