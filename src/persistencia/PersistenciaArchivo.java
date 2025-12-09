package persistencia;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.IOException;

import sistema.Plataforma;

public class PersistenciaArchivo {

    private PersistenciaArchivo() { }

    public static boolean guardar(Plataforma plataforma, String carpetaDestino) {
        if (plataforma == null || carpetaDestino == null) {
            return false;
        }
        File dir = new File(carpetaDestino);
        if (!dir.exists()) {
            boolean creado = dir.mkdirs();
            if (!creado) {
                return false;
            }
        }
        File archivo = new File(dir, "plataforma.dat");
        ObjectOutputStream oos = null;
        try {
            oos = new ObjectOutputStream(new FileOutputStream(archivo));
            oos.writeObject(plataforma);
            oos.flush();
            return true;
        } catch (IOException ex) {
            return false;
        } finally {
            if (oos != null) {
                try { oos.close(); } catch (IOException e) { /* ignorar */ }
            }
        }
    }

    public static Plataforma cargar(String carpetaOrigen) {
        if (carpetaOrigen == null) {
            return null;
        }
        File dir = new File(carpetaOrigen);
        if (!dir.exists()) {
            return null;
        }
        File archivo = new File(dir, "plataforma.dat");
        if (!archivo.exists()) {
            return null;
        }
        ObjectInputStream ois = null;
        try {
            ois = new ObjectInputStream(new FileInputStream(archivo));
            Object obj = ois.readObject();
            if (obj instanceof Plataforma) {
                return (Plataforma) obj;
            }
            return null;
        } catch (IOException ex) {
            return null;
        } catch (ClassNotFoundException ex) {
            return null;
        } finally {
            if (ois != null) {
                try { ois.close(); } catch (IOException e) { /* ignorar */ }
            }
        }
    }
}
