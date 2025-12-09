package tiquetes;

import java.io.Serializable;
import java.util.Date;

import eventos.Evento;
import eventos.Localidad;

public class TiqueteNumerado extends TiqueteBasico implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int asiento;

    public TiqueteNumerado(Date fecha, String titularLogin, Evento evento, Localidad localidad, int asiento) {
        super(fecha, titularLogin, evento, localidad);
        if (asiento <= 0) {
            throw new IllegalArgumentException("El número de asiento debe ser positivo.");
        }
        this.asiento = asiento;
    }

    public int getAsiento() {
        return this.asiento;
    }
}
