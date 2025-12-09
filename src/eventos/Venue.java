package eventos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;

public class Venue implements Serializable {

    private static final long serialVersionUID = 1L;

    private String nombre;
    private String ubicacion;
    private int capacidadMaxima;
    private boolean aprobado;

    private final ArrayList<Evento> eventos;
    private final ArrayList<String> restriccionesUso;

    public Venue(String nombre, String ubicacion, int capacidadMaxima) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del venue no puede ser vacío.");
        }
        if (ubicacion == null) {
            ubicacion = "";
        }
        if (capacidadMaxima <= 0) {
            throw new IllegalArgumentException("La capacidad máxima debe ser positiva.");
        }
        this.nombre = nombre;
        this.ubicacion = ubicacion;
        this.capacidadMaxima = capacidadMaxima;
        this.aprobado = false;
        this.eventos = new ArrayList<Evento>();
        this.restriccionesUso = new ArrayList<String>();
    }

    // ---- Aprobación por administrador ----
    public void aprobar() {
        this.aprobado = true;
    }

    public boolean isAprobado() {
        return this.aprobado;
    }

    // ---- Agenda ----
    public boolean esFechaDisponible(Date fecha) {
        if (fecha == null) {
            return false;
        }
        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            Evento e = this.eventos.get(i);
            if (e == null) {
                continue;
            }
            if (e.estaCancelado()) {
                continue;
            }
            if (Evento.esMismoDia(e.getFecha(), fecha)) {
                return false;
            }
        }
        return true;
    }

    public boolean agendarEvento(Evento evento) {
        if (evento == null) {
            return false;
        }
        if (!this.aprobado) {
            return false;
        }
        if (evento.estaCancelado()) {
            return false;
        }
        if (!esFechaDisponible(evento.getFecha())) {
            return false;
        }
        if (evento.getCapacidadTotal() > this.capacidadMaxima) {
            return false;
        }
        this.eventos.add(evento);
        return true;
    }

    public boolean puedeReagendar(Evento evento, Date nuevaFecha) {
        if (evento == null || nuevaFecha == null) {
            return false;
        }
        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            Evento e = this.eventos.get(i);
            if (e == null || e == evento) {
                continue;
            }
            if (e.estaCancelado()) {
                continue;
            }
            if (Evento.esMismoDia(e.getFecha(), nuevaFecha)) {
                return false;
            }
        }
        return true;
    }

    public ArrayList<Evento> getEventos() {
        return new ArrayList<Evento>(this.eventos);
    }

    // ---- Restricciones simples ----
    public void agregarRestriccion(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return;
        }
        this.restriccionesUso.add(texto);
    }

    public ArrayList<String> getRestriccionesUso() {
        return new ArrayList<String>(this.restriccionesUso);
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

    public String getUbicacion() {
        return this.ubicacion;
    }

    public void setUbicacion(String nuevaUbicacion) {
        if (nuevaUbicacion != null) {
            this.ubicacion = nuevaUbicacion;
        }
    }

    public int getCapacidadMaxima() {
        return this.capacidadMaxima;
    }

    public void setCapacidadMaxima(int nuevaCapacidad) {
        if (nuevaCapacidad > 0) {
            this.capacidadMaxima = nuevaCapacidad;
        }
    }

    public static int diaDelAnio(Date fecha) {
        if (fecha == null) {
            return -1;
        }
        Calendar c = Calendar.getInstance();
        c.setTime(fecha);
        return c.get(Calendar.DAY_OF_YEAR);
    }

    @Override
    public String toString() {
        return "Venue{nombre=" + nombre + ", ubicacion=" + ubicacion
                + ", capacidadMaxima=" + capacidadMaxima + ", aprobado=" + aprobado + "}";
    }
}
