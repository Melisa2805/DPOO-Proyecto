package tiquetes;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;

public class TiqueteDeluxe extends TiqueteMultiple implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<String> beneficios;

    public TiqueteDeluxe(Date fechaReferencia, String titularLogin, double precioBasePaquete) {
        super(fechaReferencia, titularLogin, precioBasePaquete);
        this.beneficios = new ArrayList<String>();
    }

    @Override
    public boolean esTransferible() {
        return false; // Paquetes Deluxe NO se pueden transferir
    }

    @Override
    public boolean transferirTodoPaquete(String nuevoTitularLogin, boolean autenticado) {
        return false;
    }

    @Override
    public boolean transferirA(String nuevoTitularLogin, boolean autenticado) {
        return false;
    }

    public ArrayList<String> getBeneficios() {
        return new ArrayList<String>(this.beneficios);
    }

    public void agregarBeneficio(String beneficio) {
        if (beneficio == null || beneficio.trim().isEmpty()) {
            return;
        }
        this.beneficios.add(beneficio);
    }
}
