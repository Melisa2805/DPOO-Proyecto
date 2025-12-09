package usuarios;

import java.io.Serializable;
import java.util.ArrayList;

import eventos.Evento;
import eventos.Venue;

public class Organizador extends Cliente implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<Evento> eventos;
    private final ArrayList<Venue> venuesSugeridos;

    // Nuevo: estado de aprobación por parte del administrador (requisito P2)
    private boolean aprobado;

    private Administrador administrador;

    public Organizador(String login, String password, String nombre) {
        super(login, password, nombre);
        this.eventos = new ArrayList<Evento>();
        this.venuesSugeridos = new ArrayList<Venue>();
        this.administrador = null;
        this.aprobado = false; // por defecto NO aprobado hasta que el admin lo marque
    }

    public void setAdministrador(Administrador admin) {
        this.administrador = admin;
    }

    public Administrador getAdministrador() {
        return this.administrador;
    }

    public void registrarEventoPropio(Evento evento) {
        if (evento == null) {
            return;
        }
        this.eventos.add(evento);
        if (this.administrador != null) {
            this.administrador.registrarEvento(evento);
        }
    }

    public boolean sugerirVenue(Venue venue) {
        if (venue == null) {
            return false;
        }
        this.venuesSugeridos.add(venue);
        if (this.administrador != null) {
            return this.administrador.recibirSugerenciaVenue(this, venue);
        }
        return true;
    }

    public ArrayList<Evento> getEventos() {
        return new ArrayList<Evento>(this.eventos);
    }

    public ArrayList<Venue> getVenuesSugeridos() {
        return new ArrayList<Venue>(this.venuesSugeridos);
    }

    // --- Aprobación ---

    /** Indica si el organizador ya fue aprobado por el administrador. */
    public boolean isAprobado() {
        return this.aprobado;
    }

    /**
     * Marca al organizador como aprobado. Nota: acceso paquete para que lo llame
     * únicamente el administrador (que está en el mismo paquete 'usuarios').
     */
    void marcarAprobadoPorAdmin() {
        this.aprobado = true;
    }
}
