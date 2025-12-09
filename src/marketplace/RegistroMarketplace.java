package marketplace;

import java.io.Serializable;
import java.util.Date;

public class RegistroMarketplace implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Date fechaHora;
    private final String tipo;
    private final String descripcion;

    public RegistroMarketplace(String tipo, String descripcion) {
        if (tipo == null) {
            tipo = "";
        }
        if (descripcion == null) {
            descripcion = "";
        }
        this.fechaHora = new Date();
        this.tipo = tipo;
        this.descripcion = descripcion;
    }

    public Date getFechaHora() {
        return new Date(this.fechaHora.getTime());
    }

    public String getTipo() {
        return this.tipo;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    @Override
    public String toString() {
        return "[" + fechaHora + "] " + tipo + " - " + descripcion;
    }
}
