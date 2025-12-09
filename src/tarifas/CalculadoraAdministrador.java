package tarifas;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;

import eventos.Evento;
import tiquetes.Tiquete;
import tiquetes.TiqueteBasico;
import usuarios.Organizador;

public class CalculadoraAdministrador implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<Evento> eventos;

    public CalculadoraAdministrador() {
        this.eventos = new ArrayList<Evento>();
    }

    public CalculadoraAdministrador(ArrayList<Evento> eventosIniciales) {
        if (eventosIniciales == null) {
            this.eventos = new ArrayList<Evento>();
        } else {
            this.eventos = new ArrayList<Evento>(eventosIniciales);
        }
    }

    public void agregarEvento(Evento e) {
        if (e == null) {
            return;
        }
        if (!this.eventos.contains(e)) {
            this.eventos.add(e);
        }
    }

    public void agregarEventos(ArrayList<Evento> lista) {
        if (lista == null) {
            return;
        }
        for (int i = 0; i < lista.size(); i = i + 1) {
            agregarEvento(lista.get(i));
        }
    }

    public ArrayList<Evento> getEventos() {
        return new ArrayList<Evento>(this.eventos);
    }

    // ---- Ganancias/ingresos GLOBAL ----
    public double calcularGananciaServicioGlobal() {
        double suma = 0.0;
        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            suma = suma + calcularGananciaServicioPorEvento(this.eventos.get(i));
        }
        return suma;
    }

    public double calcularIngresoEmisionGlobal() {
        int cantidad = 0;
        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            cantidad = cantidad + contarTiquetesEvento(this.eventos.get(i));
        }
        return cantidad * Tiquete.getCostoEmisionFijo();
    }

    // ---- Por evento ----
    public double calcularGananciaServicioPorEvento(Evento evento) {
        if (evento == null) {
            return 0.0;
        }
        double suma = 0.0;
        ArrayList<TiqueteBasico> tiqs = evento.getTiquetes();
        for (int i = 0; i < tiqs.size(); i = i + 1) {
            Tiquete t = tiqs.get(i);
            double total = asegurarPrecio(t);
            double p = t.getPorcentajeServicio();
            double base = baseDesdeTotal(total, p);
            double serv = base * p;
            suma = suma + serv;
        }
        return suma;
    }

    public double calcularIngresoEmisionPorEvento(Evento evento) {
        if (evento == null) {
            return 0.0;
        }
        int cant = contarTiquetesEvento(evento);
        return cant * Tiquete.getCostoEmisionFijo();
    }

    // ---- Por organizador ----
    public double calcularGananciaServicioPorOrganizador(Organizador org) {
        if (org == null) {
            return 0.0;
        }
        double suma = 0.0;
        for (int i = 0; i < this.eventos.size(); i++) {
            Evento e = this.eventos.get(i);
            if (mismoOrganizador(e, org)) {
                suma = suma + calcularGananciaServicioPorEvento(e);
            }
        }
        return suma;
    }

    public double calcularIngresoEmisionPorOrganizador(Organizador org) {
        if (org == null) {
            return 0.0;
        }
        int cantidad = 0;
        for (int i = 0; i < this.eventos.size(); i++) {
            Evento e = this.eventos.get(i);
            if (mismoOrganizador(e, org)) {
                cantidad = cantidad + contarTiquetesEvento(e);
            }
        }
        return cantidad * Tiquete.getCostoEmisionFijo();
    }

    public double calcularGananciaServicioPorRango(Date desde, Date hasta) {
        double suma = 0.0;
        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            Evento e = this.eventos.get(i);
            if (fechaEnRango(e.getFecha(), desde, hasta)) {
                suma = suma + calcularGananciaServicioPorEvento(e);
            }
        }
        return suma;
    }

    // ---- Helpers ----
    private static int contarTiquetesEvento(Evento e) {
        if (e == null) {
            return 0;
        }
        return e.getTiquetes().size();
    }

    private static boolean fechaEnRango(Date fecha, Date desde, Date hasta) {
        if (fecha == null) {
            return false;
        }
        if (desde != null && fecha.before(desde)) {
            return false;
        }
        if (hasta != null && fecha.after(hasta)) {
            return false;
        }
        return true;
    }

    private static double asegurarPrecio(Tiquete t) {
        double total = t.getPrecio();
        if (total <= 0.0) {
            t.recalcularPrecioFinal();
            total = t.getPrecio();
        }
        return total;
    }

    private static double baseDesdeTotal(double total, double porcentajeServicio) {
        double base = (total - Tiquete.getCostoEmisionFijo()) / (1.0 + porcentajeServicio);
        if (base < 0.0) {
            base = 0.0;
        }
        return base;
    }

    private static boolean mismoOrganizador(Evento e, Organizador org) {
        if (e == null || org == null || e.getOrganizador() == null) {
            return false;
        }
        return org.getLogin().equals(e.getOrganizador().getLogin());
    }
}
