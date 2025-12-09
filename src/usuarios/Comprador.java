package usuarios;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;

import transacciones.Transaccion;

public class Comprador extends Cliente implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<Transaccion> transacciones;

    public Comprador(String login, String password, String nombre) {
        super(login, password, nombre);
        this.transacciones = new ArrayList<Transaccion>();
    }

    public void registrarTransaccion(Transaccion transaccion) {
        if (transaccion == null) {
            return;
        }
        this.transacciones.add(transaccion);
    }

    public ArrayList<Transaccion> getTransacciones() {
        return new ArrayList<Transaccion>(this.transacciones);
    }

    public int getCantidadTransacciones() {
        return this.transacciones.size();
    }

    public java.util.List<Transaccion> verTransacciones() {
        return Collections.unmodifiableList(this.transacciones);
    }
}
