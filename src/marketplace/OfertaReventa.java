package marketplace;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Random;

import tiquetes.TiqueteBasico;

public class OfertaReventa implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ESTADO_ACTIVA = "ACTIVA";
    public static final String ESTADO_ELIMINADA_VENDEDOR = "ELIMINADA_VENDEDOR";
    public static final String ESTADO_ELIMINADA_ADMIN = "ELIMINADA_ADMIN";
    public static final String ESTADO_VENDIDA = "VENDIDA";

    private static final Random RNG = new Random();
    private static final HashSet<Integer> IDS_USADOS = new HashSet<Integer>();

    private final int id;
    private final String vendedorLogin;
    private final ArrayList<TiqueteBasico> tiquetes;
    private final Date fechaCreacion;
    private double precioSugerido;
    private String estado;
    private Date fechaCierre;

    private final ArrayList<Contraoferta> contraofertas;

    public OfertaReventa(String vendedorLogin, ArrayList<TiqueteBasico> tiquetes, double precioSugerido) {
        if (vendedorLogin == null || vendedorLogin.trim().isEmpty()) {
            throw new IllegalArgumentException("El login del vendedor no puede ser vacío.");
        }
        if (tiquetes == null || tiquetes.isEmpty()) {
            throw new IllegalArgumentException("La oferta debe contener al menos un tiquete.");
        }
        if (precioSugerido <= 0.0) {
            throw new IllegalArgumentException("El precio sugerido debe ser positivo.");
        }
        this.id = generarIdUnico();
        this.vendedorLogin = vendedorLogin;
        this.tiquetes = new ArrayList<TiqueteBasico>(tiquetes);
        this.fechaCreacion = new Date();
        this.precioSugerido = precioSugerido;
        this.estado = ESTADO_ACTIVA;
        this.fechaCierre = null;
        this.contraofertas = new ArrayList<Contraoferta>();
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
            throw new IllegalStateException("No fue posible generar un id único para la oferta.");
        }
        return id;
    }

    public int getId() {
        return this.id;
    }

    public String getVendedorLogin() {
        return this.vendedorLogin;
    }

    public ArrayList<TiqueteBasico> getTiquetes() {
        return new ArrayList<TiqueteBasico>(this.tiquetes);
    }

    public double getPrecioSugerido() {
        return this.precioSugerido;
    }

    public void setPrecioSugerido(double nuevoPrecio) {
        if (nuevoPrecio > 0.0) {
            this.precioSugerido = nuevoPrecio;
        }
    }

    public String getEstado() {
        return this.estado;
    }

    public boolean estaActiva() {
        return ESTADO_ACTIVA.equals(this.estado);
    }

    public Date getFechaCreacion() {
        return new Date(this.fechaCreacion.getTime());
    }

    public Date getFechaCierre() {
        if (this.fechaCierre == null) {
            return null;
        }
        return new Date(this.fechaCierre.getTime());
    }

    void marcarEliminadaPorVendedor() {
        if (!ESTADO_ACTIVA.equals(this.estado)) {
            return;
        }
        this.estado = ESTADO_ELIMINADA_VENDEDOR;
        this.fechaCierre = new Date();
    }

    void marcarEliminadaPorAdmin() {
        if (!ESTADO_ACTIVA.equals(this.estado)) {
            return;
        }
        this.estado = ESTADO_ELIMINADA_ADMIN;
        this.fechaCierre = new Date();
    }

    void marcarVendida() {
        if (!ESTADO_ACTIVA.equals(this.estado)) {
            return;
        }
        this.estado = ESTADO_VENDIDA;
        this.fechaCierre = new Date();
    }

    public ArrayList<Contraoferta> getContraofertas() {
        return new ArrayList<Contraoferta>(this.contraofertas);
    }

    void agregarContraoferta(Contraoferta contraoferta) {
        if (contraoferta == null) {
            return;
        }
        this.contraofertas.add(contraoferta);
    }

    public Contraoferta buscarContraofertaPorId(int idContraoferta) {
        for (int i = 0; i < this.contraofertas.size(); i++) {
            Contraoferta c = this.contraofertas.get(i);
            if (c.getId() == idContraoferta) {
                return c;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return "OfertaReventa{id=" + id + ", vendedor=" + vendedorLogin + ", precioSugerido=" + precioSugerido
                + ", estado=" + estado + ", tiquetes=" + tiquetes.size() + "}";
    }
}
