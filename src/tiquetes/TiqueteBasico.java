package tiquetes;

import java.io.Serializable;
import java.util.Date;

import eventos.Evento;
import eventos.Localidad;

public class TiqueteBasico extends Tiquete implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Evento evento;
    private final Localidad localidad;
    private TiqueteMultiple paqueteOrigen;

    public TiqueteBasico(Date fecha, String titularLogin, Evento evento, Localidad localidad) {
        super(fecha, titularLogin);
        if (evento == null) {
            throw new IllegalArgumentException("El evento no puede ser nulo.");
        }
        if (localidad == null) {
            throw new IllegalArgumentException("La localidad no puede ser nula.");
        }
        this.evento = evento;
        this.localidad = localidad;
        this.paqueteOrigen = null;
    }

    @Override
    protected double calcularPrecioBaseSinRecargos() {
        return this.localidad.precioVigente(new Date());
    }

    @Override
    public boolean esTransferible() {
        if (this.paqueteOrigen instanceof TiqueteDeluxe) {
            return false;
        }
        return super.esTransferible();
    }

    public Evento getEvento() {
        return this.evento;
    }

    public Localidad getLocalidad() {
        return this.localidad;
    }

    void asignarPaqueteOrigen(TiqueteMultiple paquete) {
        this.paqueteOrigen = paquete;
    }

    public TiqueteMultiple getPaqueteOrigen() {
        return this.paqueteOrigen;
    }
}
