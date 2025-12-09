package eventos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;

import tiquetes.TiqueteBasico;

public class Localidad implements Serializable {

    private static final long serialVersionUID = 1L;

    // ---- Datos ----
    private String nombre;
    private int capacidad;
    private double precioBase;
    private boolean numerada;

    // ---- Oferta (descuento en ventana) ----
    private boolean ofertaActiva;
    private double ofertaPorcentaje; // 0.20 => 20%
    private Date ofertaDesde;
    private Date ofertaHasta;

    // ---- Asientos numerados ----
    private final HashSet<Integer> asientosOcupados;

    private final ArrayList<TiqueteBasico> tiquetes;

    public Localidad(String nombre, int capacidad, double precioBase, boolean numerada) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la localidad no puede ser vacío.");
        }
        if (capacidad < 0) {
            throw new IllegalArgumentException("La capacidad de la localidad no puede ser negativa.");
        }
        if (precioBase < 0.0) {
            throw new IllegalArgumentException("El precio base no puede ser negativo.");
        }
        this.nombre = nombre;
        this.capacidad = capacidad;
        this.precioBase = precioBase;
        this.numerada = numerada;

        this.ofertaActiva = false;
        this.ofertaPorcentaje = 0.0;
        this.ofertaDesde = null;
        this.ofertaHasta = null;

        this.asientosOcupados = new HashSet<Integer>();
        this.tiquetes = new ArrayList<TiqueteBasico>();
    }

    // ---- Ofertas ----
    public boolean activarOferta(double porcentaje, Date desde, Date hasta) {
        if (porcentaje <= 0.0) {
            return false;
        }
        if (desde == null || hasta == null) {
            return false;
        }
        if (!hasta.after(desde)) {
            return false;
        }
        this.ofertaActiva = true;
        this.ofertaPorcentaje = porcentaje;
        this.ofertaDesde = new Date(desde.getTime());
        this.ofertaHasta = new Date(hasta.getTime());
        return true;
    }

    public void desactivarOferta() {
        this.ofertaActiva = false;
        this.ofertaPorcentaje = 0.0;
        this.ofertaDesde = null;
        this.ofertaHasta = null;
    }

    public double precioVigente(Date ahora) {
        if (ahora == null) {
            ahora = new Date();
        }
        if (this.ofertaActiva && !ahora.before(this.ofertaDesde) && !ahora.after(this.ofertaHasta)) {
            double descuento = this.precioBase * this.ofertaPorcentaje;
            double p = this.precioBase - descuento;
            if (p < 0.0) {
                p = 0.0;
            }
            return p;
        }
        return this.precioBase;
    }

    // ---- Asientos ----
    public boolean reservarAsiento(int asiento) {
        if (!this.numerada) {
            return false;
        }
        if (asiento <= 0 || asiento > this.capacidad) {
            return false;
        }
        if (this.asientosOcupados.contains(asiento)) {
            return false;
        }
        this.asientosOcupados.add(asiento);
        return true;
    }

    public boolean liberarAsiento(int asiento) {
        if (!this.numerada) {
            return false;
        }
        if (asiento <= 0 || asiento > this.capacidad) {
            return false;
        }
        return this.asientosOcupados.remove(asiento);
    }

    public boolean estaAsientoOcupado(int asiento) {
        return this.asientosOcupados.contains(asiento);
    }

    public boolean esNumerada() {
        return this.numerada;
    }

    public void registrarTiquete(TiqueteBasico t) {
        if (t == null) {
            return;
        }
        this.tiquetes.add(t);
    }

    public ArrayList<TiqueteBasico> getTiquetes() {
        return new ArrayList<TiqueteBasico>(this.tiquetes);
    }

    // ---- Getters / Setters ----
    public String getNombre() {
        return this.nombre;
    }

    public void setNombre(String nuevoNombre) {
        if (nuevoNombre != null && !nuevoNombre.trim().isEmpty()) {
            this.nombre = nuevoNombre;
        }
    }

    public int getCapacidad() {
        return this.capacidad;
    }

    public void setCapacidad(int nuevaCapacidad) {
        if (nuevaCapacidad >= 0) {
            this.capacidad = nuevaCapacidad;
        }
    }

    public double getPrecioBase() {
        return this.precioBase;
    }

    public void setPrecioBase(double nuevoPrecio) {
        if (nuevoPrecio >= 0.0) {
            this.precioBase = nuevoPrecio;
        }
    }

    public boolean isOfertaActiva() {
        return this.ofertaActiva;
    }

    public double getOfertaPorcentaje() {
        return this.ofertaPorcentaje;
    }

    public Date getOfertaDesde() {
        if (this.ofertaDesde == null) {
            return null;
        }
        return new Date(this.ofertaDesde.getTime());
    }

    public Date getOfertaHasta() {
        if (this.ofertaHasta == null) {
            return null;
        }
        return new Date(this.ofertaHasta.getTime());
    }

    @Override
    public String toString() {
        return "Localidad{nombre=" + nombre + ", capacidad=" + capacidad + ", precioBase=" + precioBase + ", numerada=" + numerada + "}";
    }
}
