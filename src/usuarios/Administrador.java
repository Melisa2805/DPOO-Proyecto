package usuarios;

import java.io.Serializable;
import java.util.ArrayList;

import eventos.Evento;
import eventos.Venue;
import tiquetes.Tiquete;
import transacciones.Transaccion;

public class Administrador extends Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<Evento> eventos;
    private final ArrayList<Evento> eventosCancelados;
    private final ArrayList<Venue> venuesCreados;
    private final ArrayList<Venue> venuesAprobados;
    private final ArrayList<Transaccion> transacciones;
    private final ArrayList<Organizador> organizadores;

    private double costoEmisionFijo;
    private double porcentajeServicioMusical;
    private double porcentajeServicioCultural;
    private double porcentajeServicioDeportivo;
    private double porcentajeServicioReligioso;

    public Administrador(String login, String password, String nombre) {
        super(login, password, nombre);
        this.eventos = new ArrayList<Evento>();
        this.eventosCancelados = new ArrayList<Evento>();
        this.venuesCreados = new ArrayList<Venue>();
        this.venuesAprobados = new ArrayList<Venue>();
        this.transacciones = new ArrayList<Transaccion>();
        this.organizadores = new ArrayList<Organizador>();
        this.costoEmisionFijo = 0.0;
        this.porcentajeServicioMusical = 0.0;
        this.porcentajeServicioCultural = 0.0;
        this.porcentajeServicioDeportivo = 0.0;
        this.porcentajeServicioReligioso = 0.0;
    }

    // --- Organizadores ---
    public void registrarOrganizador(Organizador org) {
        if (org == null) {
            return;
        }
        if (!this.organizadores.contains(org)) {
            this.organizadores.add(org);
            org.setAdministrador(this);
        }
    }

    public ArrayList<Organizador> getOrganizadores() {
        return new ArrayList<Organizador>(this.organizadores);
    }

    /** Nuevo: aprueba formalmente a un organizador (requisito P2). */
    public boolean aprobarOrganizador(Organizador org) {
        if (org == null) {
            return false;
        }
        if (!this.organizadores.contains(org)) {
            this.organizadores.add(org);
            org.setAdministrador(this);
        }
        org.marcarAprobadoPorAdmin();
        return true;
    }

    // --- Eventos ---
    public void registrarEvento(Evento evento) {
        if (evento == null) {
            return;
        }
        if (!this.eventos.contains(evento)) {
            this.eventos.add(evento);
        }
    }

    public boolean cancelarEventoPorIrregularidad(Evento evento) {
        if (evento == null) {
            return false;
        }
        if (this.eventosCancelados.contains(evento)) {
            return false;
        }
        this.eventosCancelados.add(evento);
        evento.cancelarPorAdmin();
        return true;
    }

    public boolean esEventoCancelado(Evento evento) {
        if (evento == null) {
            return false;
        }
        return this.eventosCancelados.contains(evento);
    }

    public ArrayList<Evento> getEventos() {
        return new ArrayList<Evento>(this.eventos);
    }

    public ArrayList<Evento> getEventosCancelados() {
        return new ArrayList<Evento>(this.eventosCancelados);
    }

    // --- Venues ---
    public void crearVenue(Venue venue) {
        if (venue == null) {
            return;
        }
        this.venuesCreados.add(venue);
    }

    public boolean recibirSugerenciaVenue(Organizador org, Venue venue) {
        return org != null && venue != null;
    }

    public boolean aprobarVenue(Venue venue) {
        if (venue == null) {
            return false;
        }
        if (!this.venuesAprobados.contains(venue)) {
            this.venuesAprobados.add(venue);
        }
        venue.aprobar();
        return true;
    }

    public ArrayList<Venue> getVenuesCreados() {
        return new ArrayList<Venue>(this.venuesCreados);
    }

    public ArrayList<Venue> getVenuesAprobados() {
        return new ArrayList<Venue>(this.venuesAprobados);
    }

    // --- Políticas económicas ---
    public void setCostoEmisionFijo(double valor) {
        if (valor < 0.0) {
            throw new IllegalArgumentException("El costo de emisión no puede ser negativo.");
        }
        this.costoEmisionFijo = valor;
        Tiquete.setCostoEmisionFijo(valor); // Sincroniza valor global
    }

    public double getCostoEmisionFijo() {
        return this.costoEmisionFijo;
    }

    public void setPorcentajeServicioMusical(double porcentaje) {
        validarPorcentaje(porcentaje);
        this.porcentajeServicioMusical = porcentaje;
    }

    public void setPorcentajeServicioCultural(double porcentaje) {
        validarPorcentaje(porcentaje);
        this.porcentajeServicioCultural = porcentaje;
    }

    public void setPorcentajeServicioDeportivo(double porcentaje) {
        validarPorcentaje(porcentaje);
        this.porcentajeServicioDeportivo = porcentaje;
    }

    public void setPorcentajeServicioReligioso(double porcentaje) {
        validarPorcentaje(porcentaje);
        this.porcentajeServicioReligioso = porcentaje;
    }

    public double getPorcentajeServicioMusical() {
        return this.porcentajeServicioMusical;
    }

    public double getPorcentajeServicioCultural() {
        return this.porcentajeServicioCultural;
    }

    public double getPorcentajeServicioDeportivo() {
        return this.porcentajeServicioDeportivo;
    }

    public double getPorcentajeServicioReligioso() {
        return this.porcentajeServicioReligioso;
    }

    public double obtenerPorcentajeParaTipo(String tipo) {
        if (tipo == null) {
            return 0.0;
        }
        String t = tipo.trim().toLowerCase();
        if ("musical".equals(t)) return this.porcentajeServicioMusical;
        if ("cultural".equals(t)) return this.porcentajeServicioCultural;
        if ("deportivo".equals(t)) return this.porcentajeServicioDeportivo;
        if ("religioso".equals(t)) return this.porcentajeServicioReligioso;
        return 0.0;
    }

    private void validarPorcentaje(double p) {
        if (p < 0.0) {
            throw new IllegalArgumentException("El porcentaje de servicio no puede ser negativo.");
        }
    }

    // --- Transacciones de plataforma ---
    public void registrarTransaccion(Transaccion t) {
        if (t == null) {
            return;
        }
        this.transacciones.add(t);
    }

    public ArrayList<Transaccion> getTransacciones() {
        return new ArrayList<Transaccion>(this.transacciones);
    }

    public boolean acreditarReembolso(Cliente cliente, double monto, String motivo) {
        if (cliente == null) {
            return false;
        }
        if (monto <= 0.0) {
            return false;
        }
        cliente.depositarSaldo(monto);
        return true;
    }

    public double calcularReembolsoCancelacionAdmin(double precioPagado) {
        double monto = precioPagado - this.costoEmisionFijo;
        if (monto < 0.0) {
            monto = 0.0;
        }
        return monto;
    }

    public double calcularReembolsoInsolvenciaOrganizador(double precioBase) {
        if (precioBase < 0.0) {
            return 0.0;
        }
        return precioBase;
    }
}
