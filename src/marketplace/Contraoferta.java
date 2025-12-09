package marketplace;

import java.io.Serializable;
import java.util.Date;
import java.util.HashSet;
import java.util.Random;

public class Contraoferta implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_ACEPTADA = "ACEPTADA";
    public static final String ESTADO_RECHAZADA = "RECHAZADA";

    private static final Random RNG = new Random();
    private static final HashSet<Integer> IDS_USADOS = new HashSet<Integer>();

    private final int id;
    private final int idOferta;
    private final String compradorLogin;
    private final double precioPropuesto;
    private final Date fechaHora;
    private String estado;

    public Contraoferta(int idOferta, String compradorLogin, double precioPropuesto) {
        if (idOferta < 0) {
            throw new IllegalArgumentException("El id de la oferta no es válido.");
        }
        if (compradorLogin == null || compradorLogin.trim().isEmpty()) {
            throw new IllegalArgumentException("El login del comprador no puede ser vacío.");
        }
        if (precioPropuesto <= 0.0) {
            throw new IllegalArgumentException("El precio propuesto debe ser positivo.");
        }
        this.id = generarIdUnico();
        this.idOferta = idOferta;
        this.compradorLogin = compradorLogin;
        this.precioPropuesto = precioPropuesto;
        this.fechaHora = new Date();
        this.estado = ESTADO_PENDIENTE;
    }

    private static int generarIdUnico() {
        int id = -1;
        int intentos = 0;
        int maxIntentos = 1_000_000;
        while (intentos < maxIntentos) {
            int candidato = RNG.nextInt(1_000_000);
            if (!IDS_USADOS.contains(candidato)) {
                IDS_USADOS.add(candidato);
                id = candidato;
                break;
            }
            intentos = intentos + 1;
        }
        if (id == -1) {
            throw new IllegalStateException("No fue posible generar un id único para la contraoferta.");
        }
        return id;
    }

    public boolean aceptar() {
        if (!ESTADO_PENDIENTE.equals(this.estado)) {
            return false;
        }
        this.estado = ESTADO_ACEPTADA;
        return true;
    }

    public boolean rechazar() {
        if (!ESTADO_PENDIENTE.equals(this.estado)) {
            return false;
        }
        this.estado = ESTADO_RECHAZADA;
        return true;
    }

    public int getId() {
        return this.id;
    }

    public int getIdOferta() {
        return this.idOferta;
    }

    public String getCompradorLogin() {
        return this.compradorLogin;
    }

    public double getPrecioPropuesto() {
        return this.precioPropuesto;
    }

    public Date getFechaHora() {
        return new Date(this.fechaHora.getTime());
    }

    public String getEstado() {
        return this.estado;
    }

    @Override
    public String toString() {
        return "Contraoferta{id=" + id + ", oferta=" + idOferta + ", comprador=" + compradorLogin
                + ", precio=" + precioPropuesto + ", estado=" + estado + "}";
    }
}
