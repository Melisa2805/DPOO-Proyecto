package interfaz;

import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JOptionPane;

import com.google.zxing.WriterException;

import eventos.Evento;
import tiquetes.TiqueteBasico;

public class VentanaImprimirTiquete extends JDialog {

    private static final long serialVersionUID = 1L;

    private final TiqueteBasico tiquete;

    public VentanaImprimirTiquete(Frame owner, TiqueteBasico tiquete) {
        super(owner, "Impresión de tiquete", true);
        this.tiquete = tiquete;

        setLayout(new BorderLayout(10, 10));

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        Evento evento = tiquete.getEvento();
        Date fechaEvento = evento.getFecha();
        Date fechaImpresion = new Date();

        String textoInfo = "Evento: " + evento.getNombre()
                + "\nID Tiquete: " + tiquete.getIdUnico()
                + "\nFecha del evento: " + sdf.format(fechaEvento)
                + "\nFecha de impresión: " + sdf.format(fechaImpresion)
                + "\nTitular: " + tiquete.getTitularLogin();

        JTextArea area = new JTextArea(textoInfo);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        add(new JScrollPane(area), BorderLayout.CENTER);

        // Contenido del QR: concatenar datos clave
        String contenidoQR = evento.getNombre()
                + "|" + tiquete.getIdUnico()
                + "|" + sdf.format(fechaEvento)
                + "|" + sdf.format(fechaImpresion);

        JLabel etiquetaQR = new JLabel("Generando código QR...");
        etiquetaQR.setHorizontalAlignment(JLabel.CENTER);

        try {
            BufferedImage imgQR = GeneradorCodigoQR.generarQR(contenidoQR, 250, 250);
            Image esc = imgQR.getScaledInstance(250, 250, Image.SCALE_SMOOTH);
            etiquetaQR.setIcon(new ImageIcon(esc));
            etiquetaQR.setText("");
        } catch (WriterException ex) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible generar el código QR: " + ex.getMessage(),
                    "Error QR", JOptionPane.ERROR_MESSAGE);
        }

        JPanel panelSur = new JPanel();
        panelSur.add(etiquetaQR);

        add(panelSur, BorderLayout.SOUTH);

        // MARCAR el tiquete como impreso (regla de P3)
        tiquete.marcarImpreso();

        setSize(400, 450);
        setLocationRelativeTo(owner);
    }
}
