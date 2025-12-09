package tarifas;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;

import eventos.Evento;
import tiquetes.Tiquete;
import tiquetes.TiqueteBasico;

public class CalculadoraOrganizador implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<Evento> eventos;

    public CalculadoraOrganizador() {
        this.eventos = new ArrayList<Evento>();
    }

    public CalculadoraOrganizador(ArrayList<Evento> eventosIniciales) {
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

    // ---- Ventas base (sin recargos) ----
    public double calcularVentasBaseGlobal() {
        double suma = 0.0;
        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            suma = suma + calcularVentasBasePorEvento(this.eventos.get(i));
        }
        return suma;
    }

    public double calcularVentasBasePorEvento(Evento evento) {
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
            suma = suma + base;
        }
        return suma;
    }

    public double calcularVentasBasePorLocalidad(Evento evento, String nombreLocalidad) {
        if (evento == null || nombreLocalidad == null) {
            return 0.0;
        }
        double suma = 0.0;
        ArrayList<TiqueteBasico> tiqs = evento.getTiquetes();
        for (int i = 0; i < tiqs.size(); i = i + 1) {
            TiqueteBasico tb = tiqs.get(i);
            if (tb.getLocalidad() != null && nombreLocalidad.equals(tb.getLocalidad().getNombre())) {
                double total = asegurarPrecio(tb);
                double p = tb.getPorcentajeServicio();
                double base = baseDesdeTotal(total, p);
                suma = suma + base;
            }
        }
        return suma;
    }

    // ---- Métricas de apoyo ----
    public int contarVendidosEvento(Evento evento) {
        if (evento == null) {
            return 0;
        }
        return evento.getTiquetes().size();
    }

    public int contarDisponiblesEvento(Evento evento) {
        if (evento == null) {
            return 0;
        }
        return evento.getDisponiblesTotales();
    }

    public double porcentajeVendidoEvento(Evento evento) {
        if (evento == null) {
            return 0.0;
        }
        return evento.getPorcentajeVendidoGlobal();
    }

    public double porcentajeVendidoLocalidad(Evento evento, String nombreLocalidad) {
        if (evento == null || nombreLocalidad == null) {
            return 0.0;
        }
        return evento.getPorcentajeVendidoLocalidad(nombreLocalidad);
    }

    public double calcularVentasBasePorRango(Date desde, Date hasta) {
        double suma = 0.0;
        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            Evento e = this.eventos.get(i);
            if (fechaEnRango(e.getFecha(), desde, hasta)) {
                suma = suma + calcularVentasBasePorEvento(e);
            }
        }
        return suma;
    }

    // ---- Helpers ----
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
        double base = (total - tiquetes.Tiquete.getCostoEmisionFijo()) / (1.0 + porcentajeServicio);
        if (base < 0.0) {
            base = 0.0;
        }
        return base;
    }
}
