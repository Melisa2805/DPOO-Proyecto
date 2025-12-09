package eventos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;

import tiquetes.TiqueteBasico;
import tiquetes.TiqueteMultiple;
import tiquetes.TiqueteNumerado;
import usuarios.Organizador;

public class Evento implements Serializable {

    private static final long serialVersionUID = 1L;

    // ---- Datos básicos ----
    private String nombre;
    private Date fecha;
    private String tipo; // "musical", "cultural", "deportivo", "religioso", etc.
    private int maxTiquetes; // tope por transacción para este evento.

    // ---- Relaciones ----
    private Organizador organizador;
    private Venue venue;

    // ---- Venta / composición ----
    private final ArrayList<Localidad> localidades;
    private final ArrayList<TiqueteBasico> tiquetesEmitidos;
    private final ArrayList<TiqueteMultiple> paquetesVendidos;

    // ---- Estado ----
    private boolean canceladoPorAdmin;
    private boolean canceladoPorOrganizador;

    // ---- Constructores ----
    public Evento(String nombre, Date fecha, String tipo, int maxTiquetes, Organizador organizador, Venue venue) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del evento no puede ser vacío.");
        }
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha del evento no puede ser nula.");
        }
        if (maxTiquetes <= 0) {
            throw new IllegalArgumentException("El máximo de tiquetes por transacción debe ser positivo.");
        }
        this.nombre = nombre;
        this.fecha = new Date(fecha.getTime());
        this.tipo = tipo != null ? tipo : "";
        this.maxTiquetes = maxTiquetes;
        this.organizador = organizador;
        this.venue = null;

        this.localidades = new ArrayList<Localidad>();
        this.tiquetesEmitidos = new ArrayList<TiqueteBasico>();
        this.paquetesVendidos = new ArrayList<TiqueteMultiple>();

        this.canceladoPorAdmin = false;
        this.canceladoPorOrganizador = false;

        if (venue != null) {
            boolean ok = venue.agendarEvento(this);
            if (!ok) {
                throw new IllegalArgumentException("El venue no está disponible o no cumple requisitos.");
            }
            this.venue = venue;
        }
    }

    public Evento(String nombre, Date fecha, String tipo, int maxTiquetes, Organizador organizador) {
        this(nombre, fecha, tipo, maxTiquetes, organizador, null);
    }

    // ---- Localidades ----
    public boolean agregarLocalidad(Localidad loc) {
        if (loc == null) {
            return false;
        }
        if (buscarLocalidadPorNombre(loc.getNombre()) != null) {
            return false;
        }
        int nuevaCapacidadTotal = getCapacidadTotal() + loc.getCapacidad();
        if (this.venue != null && nuevaCapacidadTotal > this.venue.getCapacidadMaxima()) {
            return false;
        }
        this.localidades.add(loc);
        return true;
    }

    public ArrayList<TiqueteBasico> getTiquetes() {
        return new ArrayList<TiqueteBasico>(this.tiquetesEmitidos);
    }

    public ArrayList<TiqueteMultiple> getPaquetesVendidos() {
        return new ArrayList<TiqueteMultiple>(this.paquetesVendidos);
    }

    public boolean eliminarLocalidadPorNombre(String nombreLocalidad) {
        Localidad l = buscarLocalidadPorNombre(nombreLocalidad);
        if (l == null) {
            return false;
        }
        if (contarTiquetesDeLocalidad(l) > 0) {
            return false;
        }
        this.localidades.remove(l);
        return true;
    }

    public Localidad buscarLocalidadPorNombre(String nombreLocalidad) {
        if (nombreLocalidad == null) {
            return null;
        }
        for (int i = 0; i < this.localidades.size(); i = i + 1) {
            Localidad l = this.localidades.get(i);
            if (nombreLocalidad.equals(l.getNombre())) {
                return l;
            }
        }
        return null;
    }

    public ArrayList<Localidad> getLocalidades() {
        return new ArrayList<Localidad>(this.localidades);
    }

    // ---- Emisión de tiquetes ----
    public boolean registrarEmisionTiqueteBasico(TiqueteBasico t) {
        if (t == null) {
            return false;
        }
        if (estaCancelado() || estaExpirado(new Date())) {
            return false;
        }
        if (t.getEvento() != this) {
            return false;
        }
        Localidad loc = t.getLocalidad();
        if (loc == null) {
            return false;
        }
        Localidad real = buscarLocalidadPorNombre(loc.getNombre());
        if (real == null) {
            return false;
        }
        int vendidos = contarTiquetesDeLocalidad(real);
        if (vendidos >= real.getCapacidad()) {
            return false;
        }
        if (t instanceof TiqueteNumerado) {
            int asiento = ((TiqueteNumerado) t).getAsiento();
            boolean reservado = real.reservarAsiento(asiento);
            if (!reservado) {
                return false;
            }
        }
        this.tiquetesEmitidos.add(t);
        real.registrarTiquete(t);
        return true;
    }

    public boolean registrarEmisionPaquete(TiqueteMultiple paquete) {
        if (paquete == null) {
            return false;
        }
        if (estaCancelado() || estaExpirado(new Date())) {
            return false;
        }
        ArrayList<TiqueteBasico> items = paquete.getItems();
        if (items.isEmpty()) {
            return false;
        }

        java.util.HashMap<String, Integer> demandaPorLocalidad = new java.util.HashMap<String, Integer>();
        java.util.ArrayList<TiqueteNumerado> numeradosAReservar = new java.util.ArrayList<TiqueteNumerado>();

        for (int i = 0; i < items.size(); i = i + 1) {
            TiqueteBasico tb = items.get(i);
            if (tb.getEvento() != this) {
                continue;
            }
            Localidad loc = tb.getLocalidad();
            if (loc == null) {
                return false;
            }
            Localidad real = buscarLocalidadPorNombre(loc.getNombre());
            if (real == null) {
                return false;
            }
            String key = real.getNombre();
            Integer actual = demandaPorLocalidad.get(key);
            if (actual == null) {
                actual = Integer.valueOf(0);
            }
            demandaPorLocalidad.put(key, Integer.valueOf(actual.intValue() + 1));

            if (tb instanceof TiqueteNumerado) {
                numeradosAReservar.add((TiqueteNumerado) tb);
            }
        }

        java.util.Iterator<java.util.Map.Entry<String, Integer>> it = demandaPorLocalidad.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<String, Integer> e = it.next();
            Localidad loc = buscarLocalidadPorNombre(e.getKey());
            int vendidos = contarTiquetesDeLocalidad(loc);
            int demanda = e.getValue().intValue();
            if (vendidos + demanda > loc.getCapacidad()) {
                return false;
            }
        }

        for (int i = 0; i < numeradosAReservar.size(); i = i + 1) {
            TiqueteNumerado tn = numeradosAReservar.get(i);
            Localidad loc = buscarLocalidadPorNombre(tn.getLocalidad().getNombre());
            if (loc == null) {
                return false;
            }
            if (tn.getAsiento() <= 0 || tn.getAsiento() > loc.getCapacidad()) {
                return false;
            }
            if (loc.estaAsientoOcupado(tn.getAsiento())) {
                return false;
            }
        }

        boolean agregueAlMenosUno = false;
        for (int i = 0; i < items.size(); i = i + 1) {
            TiqueteBasico tb = items.get(i);
            if (tb.getEvento() != this) {
                continue;
            }
            Localidad loc = buscarLocalidadPorNombre(tb.getLocalidad().getNombre());
            if (tb instanceof TiqueteNumerado) {
                loc.reservarAsiento(((TiqueteNumerado) tb).getAsiento());
            }
            this.tiquetesEmitidos.add(tb);
            loc.registrarTiquete(tb);
            agregueAlMenosUno = true;
        }
        if (agregueAlMenosUno) {
            this.paquetesVendidos.add(paquete);
        }
        return true;
    }

    // ---- Métricas ----
    public int contarTiquetesEmitidos() {
        return this.tiquetesEmitidos.size();
    }

    public int contarTiquetesDeLocalidad(Localidad localidad) {
        if (localidad == null) {
            return 0;
        }
        int c = 0;
        for (int i = 0; i < this.tiquetesEmitidos.size(); i = i + 1) {
            TiqueteBasico t = this.tiquetesEmitidos.get(i);
            if (t.getLocalidad() != null && localidad.getNombre().equals(t.getLocalidad().getNombre())) {
                c = c + 1;
            }
        }
        return c;
    }

    public int getCapacidadTotal() {
        int cap = 0;
        for (int i = 0; i < this.localidades.size(); i = i + 1) {
            cap = cap + this.localidades.get(i).getCapacidad();
        }
        return cap;
    }

    public int getDisponiblesTotales() {
        int disp = getCapacidadTotal() - contarTiquetesEmitidos();
        if (disp < 0) {
            disp = 0;
        }
        return disp;
    }

    public double getPorcentajeVendidoGlobal() {
        int cap = getCapacidadTotal();
        if (cap == 0) {
            return 0.0;
        }
        return (contarTiquetesEmitidos() * 100.0) / cap;
    }

    public double getPorcentajeVendidoLocalidad(String nombreLocalidad) {
        Localidad l = buscarLocalidadPorNombre(nombreLocalidad);
        if (l == null) {
            return 0.0;
        }
        int cap = l.getCapacidad();
        if (cap == 0) {
            return 0.0;
        }
        int vendidos = contarTiquetesDeLocalidad(l);
        return (vendidos * 100.0) / cap;
    }

    // ---- Calendario / Cancelación ----
    public boolean estaExpirado(Date ahora) {
        if (ahora == null) {
            ahora = new Date();
        }
        return this.fecha.before(ahora);
    }

    public boolean estaCancelado() {
        return this.canceladoPorAdmin || this.canceladoPorOrganizador;
    }

    public void cancelarPorAdmin() {
        this.canceladoPorAdmin = true;
    }

    public void cancelarPorOrganizador() {
        this.canceladoPorOrganizador = true;
    }

    // ---- Venue ----
    public boolean asignarVenue(Venue nuevoVenue) {
        if (nuevoVenue == null) {
            return false;
        }
        if (!nuevoVenue.isAprobado()) {
            return false;
        }
        if (!nuevoVenue.esFechaDisponible(this.fecha)) {
            return false;
        }
        if (getCapacidadTotal() > nuevoVenue.getCapacidadMaxima()) {
            return false;
        }
        boolean ok = nuevoVenue.agendarEvento(this);
        if (ok) {
            this.venue = nuevoVenue;
            return true;
        }
        return false;
    }

    public Venue getVenue() {
        return this.venue;
    }

    // ---- Getters / Setters básicos ----
    public String getNombre() {
        return this.nombre;
    }

    public void setNombre(String nuevoNombre) {
        if (nuevoNombre != null && !nuevoNombre.trim().isEmpty()) {
            this.nombre = nuevoNombre;
        }
    }

    public Date getFecha() {
        return new Date(this.fecha.getTime());
    }

    public void setFecha(Date nuevaFecha) {
        if (nuevaFecha == null) {
            return;
        }
        if (this.venue != null && !this.venue.puedeReagendar(this, nuevaFecha)) {
            return;
        }
        this.fecha = new Date(nuevaFecha.getTime());
    }

    public String getTipo() {
        return this.tipo;
    }

    public void setTipo(String nuevoTipo) {
        if (nuevoTipo != null) {
            this.tipo = nuevoTipo;
        }
    }

    public int getMaxTiquetes() {
        return this.maxTiquetes;
    }

    public void setMaxTiquetes(int nuevoMax) {
        if (nuevoMax > 0) {
            this.maxTiquetes = nuevoMax;
        }
    }

    public Organizador getOrganizador() {
        return this.organizador;
    }

    public void setOrganizador(Organizador nuevoOrganizador) {
        this.organizador = nuevoOrganizador;
    }

    // ---- Utilidad ----
    public static boolean esMismoDia(Date a, Date b) {
        if (a == null || b == null) {
            return false;
        }
        Calendar ca = Calendar.getInstance();
        ca.setTime(a);
        Calendar cb = Calendar.getInstance();
        cb.setTime(b);
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR)
                && ca.get(Calendar.MONTH) == cb.get(Calendar.MONTH)
                && ca.get(Calendar.DAY_OF_MONTH) == cb.get(Calendar.DAY_OF_MONTH);
    }

    @Override
    public String toString() {
        return "Evento{nombre=" + nombre + ", fecha=" + fecha + ", tipo=" + tipo + ", max=" + maxTiquetes + "}";
    }
}
