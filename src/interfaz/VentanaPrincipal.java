package interfaz;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import persistencia.PersistenciaArchivo;
import sistema.Plataforma;
import usuarios.Administrador;
import usuarios.Cliente;
import usuarios.Comprador;
import usuarios.Organizador;
import usuarios.Usuario;

/**
 * Ventana principal de Boletamaster (Proyecto 3).
 * Permite seleccionar el rol del usuario e iniciar sesión / registrarse.
 * Desde aquí se abren:
 * - VentanaAdministrador
 * - VentanaOrganizador
 * - VentanaCliente
 */
public class VentanaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String CARPETA_DATOS = "data/plataforma";

    private Plataforma plataforma;

    // Componentes de la UI
    private JComboBox<String> comboRol;
    private JTextField txtLogin;
    private JPasswordField txtPassword;
    private JButton btnIniciarSesion;
    private JButton btnRegistrarse;

    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                VentanaPrincipal v = new VentanaPrincipal();
                v.setVisible(true);
            }
        });
    }

    public VentanaPrincipal() {
        setTitle("Boletamaster - Ventana Principal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 260);
        setLocationRelativeTo(null);

        this.plataforma = cargarPlataforma();

        construirInterfaz();
        configurarAcciones();
    }

    // --------------------------------------------------
    // Carga y guardado de plataforma
    // --------------------------------------------------

    private Plataforma cargarPlataforma() {
        Plataforma p = PersistenciaArchivo.cargar(CARPETA_DATOS);
        if (p == null) {
            p = new Plataforma();
        }
        return p;
    }

    private boolean guardarPlataforma() {
        return PersistenciaArchivo.guardar(this.plataforma, CARPETA_DATOS);
    }

    // --------------------------------------------------
    // Construcción de la UI
    // --------------------------------------------------

    private void construirInterfaz() {
        JPanel panelCentral = new JPanel(new GridLayout(4, 2, 8, 8));
        panelCentral.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panelCentral.add(new JLabel("Rol:"));
        comboRol = new JComboBox<String>(new String[] { "Administrador", "Organizador", "Cliente" });
        panelCentral.add(comboRol);

        panelCentral.add(new JLabel("Login:"));
        txtLogin = new JTextField();
        panelCentral.add(txtLogin);

        panelCentral.add(new JLabel("Password:"));
        txtPassword = new JPasswordField();
        panelCentral.add(txtPassword);

        // Botones
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnIniciarSesion = new JButton("Iniciar sesión");
        btnRegistrarse = new JButton("Registrarse");
        panelBotones.add(btnRegistrarse);
        panelBotones.add(btnIniciarSesion);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(new JLabel("   Boletamaster - Plataforma de venta de tiquetes", JLabel.CENTER),
                BorderLayout.NORTH);
        getContentPane().add(panelCentral, BorderLayout.CENTER);
        getContentPane().add(panelBotones, BorderLayout.SOUTH);
    }

    private void configurarAcciones() {
        btnIniciarSesion.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                iniciarSesion();
            }
        });

        btnRegistrarse.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                registrarUsuario();
            }
        });
    }

    // --------------------------------------------------
    // Lógica de autenticación
    // --------------------------------------------------

    private void iniciarSesion() {
        String rol = (String) comboRol.getSelectedItem();
        String login = txtLogin.getText() != null ? txtLogin.getText().trim() : "";
        String password = new String(txtPassword.getPassword());

        if (login.isEmpty() || password.trim().isEmpty()) {
            mostrarError("El login y el password no pueden ser vacíos.");
            return;
        }

        Usuario u = plataforma.buscarUsuarioPorLogin(login);
        if (u == null) {
            mostrarError("No existe un usuario con ese login.");
            return;
        }

        if (!u.autenticar(password)) {
            mostrarError("Password incorrecto.");
            return;
        }

        if ("Administrador".equals(rol)) {
            if (!(u instanceof Administrador)) {
                mostrarError("El usuario no es un administrador.");
                return;
            }
            abrirVentanaAdministrador((Administrador) u);

        } else if ("Organizador".equals(rol)) {
            if (!(u instanceof Organizador)) {
                mostrarError("El usuario no es un organizador.");
                return;
            }
            abrirVentanaOrganizador((Organizador) u);

        } else if ("Cliente".equals(rol)) {
            if (!(u instanceof Cliente)) {
                mostrarError("El usuario no es un cliente (Comprador u Organizador).");
                return;
            }
            abrirVentanaCliente((Cliente) u);
        }
    }

    private void registrarUsuario() {
        String rol = (String) comboRol.getSelectedItem();

        if ("Administrador".equals(rol)) {
            mostrarError("El administrador debe ser creado por configuración, no vía interfaz.");
            return;
        }

        String login = txtLogin.getText() != null ? txtLogin.getText().trim() : "";
        String password = new String(txtPassword.getPassword());

        if (login.isEmpty() || password.trim().isEmpty()) {
            mostrarError("Para registrarse debe ingresar login y password.");
            return;
        }

        String nombre = JOptionPane.showInputDialog(this, "Nombre (opcional):", "Registro",
                JOptionPane.QUESTION_MESSAGE);
        if (nombre == null) {
            nombre = "";
        }

        try {
            Usuario nuevo = null;
            if ("Organizador".equals(rol)) {
                nuevo = new Organizador(login, password, nombre);
                boolean ok = plataforma.registrarOrganizador((Organizador) nuevo);
                if (!ok) {
                    mostrarError("No se pudo registrar el organizador (login duplicado u otro problema).");
                    return;
                }
                JOptionPane.showMessageDialog(this,
                        "Organizador registrado. Debe esperar aprobación del administrador.",
                        "Registro exitoso", JOptionPane.INFORMATION_MESSAGE);
            } else if ("Cliente".equals(rol)) {
                // Cliente concreto: Comprador
                nuevo = new Comprador(login, password, nombre);
                boolean ok = plataforma.registrarComprador((Comprador) nuevo);
                if (!ok) {
                    mostrarError("No se pudo registrar el comprador (login duplicado u otro problema).");
                    return;
                }
                JOptionPane.showMessageDialog(this,
                        "Cliente registrado correctamente.",
                        "Registro exitoso", JOptionPane.INFORMATION_MESSAGE);
            }

            guardarPlataforma();

        } catch (IllegalArgumentException ex) {
            mostrarError("Error al registrar usuario: " + ex.getMessage());
        }
    }

    // --------------------------------------------------
    // Apertura de ventanas específicas
    // --------------------------------------------------

    private void abrirVentanaAdministrador(Administrador admin) {
        // Asegurar que la plataforma tiene un administrador registrado
        if (plataforma.getAdministrador() == null) {
            plataforma.registrarAdministrador(admin);
            guardarPlataforma();
        }

        VentanaAdministrador v = new VentanaAdministrador(this, plataforma, admin);
        v.setVisible(true);
        setVisible(false);
    }

    private void abrirVentanaOrganizador(Organizador org) {
        VentanaOrganizador v = new VentanaOrganizador(this, plataforma, org);
        v.setVisible(true);
        setVisible(false);
    }

    private void abrirVentanaCliente(Cliente cliente) {
        VentanaCliente v = new VentanaCliente(this, plataforma, cliente);
        v.setVisible(true);
        setVisible(false);
    }

    // --------------------------------------------------
    // Utilidades
    // --------------------------------------------------

    public void volverAVentanaPrincipalDesdeHija() {
        // Se llama desde ventanas hijas cuando se cierra sesión
        this.plataforma = cargarPlataforma(); // recargar por si cambió algo
        txtPassword.setText("");
        setVisible(true);
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
