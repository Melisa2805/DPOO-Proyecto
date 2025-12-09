package tiquetes;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;

import eventos.Evento;

public class TiqueteMultiple extends Tiquete implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<TiqueteBasico> items;
    private double precioBasePaquete;
    private final ArrayList<String> detallesExtras;

    public TiqueteMultiple(Date fechaReferencia, String titularLogin, double precioBasePaquete) {
        super(fechaReferencia, titularLogin);
        if (precioBasePaquete < 0.0) {
            throw new IllegalArgumentException("El precio base del paquete no puede ser negativo.");
        }
        this.precioBasePaquete = precioBasePaquete;
        this.items = new ArrayList<TiqueteBasico>();
        this.detallesExtras = new ArrayList<String>();
    }

    @Override
    protected double calcularPrecioBaseSinRecargos() {
        return this.precioBasePaquete;
    }

    public void agregarTiquete(TiqueteBasico tiquete) {
        if (tiquete == null) {
            return;
        }
        this.items.add(tiquete);
        // Marca el paquete de origen (sirve para detectar paquetes Deluxe)
        tiquete.asignarPaqueteOrigen(this);
    }

    public boolean transferirIndividual(int indice, String nuevoTitularLogin, boolean autenticado) {
        if (indice < 0 || indice >= this.items.size()) {
            return false;
        }
        TiqueteBasico t = this.items.get(indice);
        return t.transferirA(nuevoTitularLogin, autenticado);
    }

    public boolean transferirTodoPaquete(String nuevoTitularLogin, boolean autenticado) {
        if (!esTransferible()) {
            return false;
        }
        if (!autenticado) {
            return false;
        }
        Date ahora = new Date();
        for (int i = 0; i < this.items.size(); i = i + 1) {
            TiqueteBasico t = this.items.get(i);
            if (t.estaVencido(ahora)) {
                return false;
            }
            if (t.fueTransferido()) {
                return false;
            }
        }
        boolean ok = true;
        for (int i = 0; i < this.items.size(); i = i + 1) {
            TiqueteBasico t = this.items.get(i);
            boolean parcial = t.transferirA(nuevoTitularLogin, true);
            if (!parcial) {
                ok = false;
            }
        }
        boolean propio = super.transferirA(nuevoTitularLogin, true);
        return ok && propio;
    }

    public ArrayList<TiqueteBasico> getItems() {
        return new ArrayList<TiqueteBasico>(this.items);
    }

    public ArrayList<String> getDetallesExtras() {
        return new ArrayList<String>(this.detallesExtras);
    }

    public void agregarDetalleExtra(String detalle) {
        if (detalle == null || detalle.trim().isEmpty()) {
            return;
        }
        this.detallesExtras.add(detalle);
    }

    public double getPrecioBasePaquete() {
        return this.precioBasePaquete;
    }

    public void setPrecioBasePaquete(double nuevoPrecioBase) {
        if (nuevoPrecioBase < 0.0) {
            throw new IllegalArgumentException("El precio base del paquete no puede ser negativo.");
        }
        this.precioBasePaquete = nuevoPrecioBase;
    }

    public ArrayList<Evento> getEventosInvolucrados() {
        ArrayList<Evento> lista = new ArrayList<Evento>();
        for (int i = 0; i < this.items.size(); i = i + 1) {
            Evento e = this.items.get(i).getEvento();
            boolean existe = false;
            for (int j = 0; j < lista.size(); j = j + 1) {
                if (lista.get(j) == e) {
                    existe = true;
                    break;
                }
            }
            if (!existe) {
                lista.add(e);
            }
        }
        return lista;
    }

    @Override
    public boolean estaVencido(Date ahora) {
        return super.estaVencido(ahora);
    }
}
