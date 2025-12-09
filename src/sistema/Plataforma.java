package sistema;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import marketplace.Contraoferta;
import marketplace.MarketplaceReventa;
import marketplace.OfertaReventa;
import marketplace.RegistroMarketplace;
import tiquetes.Tiquete;
import tiquetes.TiqueteBasico;
import tiquetes.TiqueteMultiple;
import tiquetes.TiqueteNumerado;
import transacciones.Transaccion;
import usuarios.Administrador;
import usuarios.Cliente;
import usuarios.Comprador;
import usuarios.Organizador;
import usuarios.Usuario;

public class Plataforma implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<Usuario> usuarios;
    private final ArrayList<Venue> venues;
    private final ArrayList<Evento> eventos;
    private final ArrayList<Transaccion> transacciones;
    private Administrador administrador;
    private final MarketplaceReventa marketplace;

    public Plataforma() {
        this.usuarios = new ArrayList<Usuario>();
        this.venues = new ArrayList<Venue>();
        this.eventos = new ArrayList<Evento>();
        this.transacciones = new ArrayList<Transaccion>();
        this.administrador = null;
        this.marketplace = new MarketplaceReventa();
    }

    // ---- Usuarios ----
    public boolean registrarAdministrador(Administrador admin) {
        if (admin == null) {
            return false;
        }
        if (this.administrador != null) {
            return false;
        }
        this.administrador = admin;
        this.usuarios.add(admin);

        ArrayList<Organizador> orgsExistentes = getOrganizadores();
        for (int i = 0; i < orgsExistentes.size(); i = i + 1) {
            this.administrador.registrarOrganizador(orgsExistentes.get(i));
        }

        for (int i = 0; i < this.venues.size(); i = i + 1) {
            this.administrador.crearVenue(this.venues.get(i));
        }

        for (int i = 0; i < this.eventos.size(); i = i + 1) {
            this.administrador.registrarEvento(this.eventos.get(i));
        }

        for (int i = 0; i < this.transacciones.size(); i = i + 1) {
            this.administrador.registrarTransaccion(this.transacciones.get(i));
        }

        return true;
    }

    public boolean registrarOrganizador(Organizador org) {
        if (org == null)
            return false;
        if (this.usuarios.contains(org))
            return false;
        this.usuarios.add(org);
        if (this.administrador != null) {
            this.administrador.registrarOrganizador(org);
        }
        return true;
    }

    public boolean aprobarOrganizador(Organizador org) {
        if (this.administrador == null || org == null) {
            return false;
        }
        return this.administrador.aprobarOrganizador(org);
    }

    public boolean registrarComprador(Comprador c) {
        if (c == null)
            return false;
        if (this.usuarios.contains(c))
            return false;
        this.usuarios.add(c);
        return true;
    }

    public Usuario buscarUsuarioPorLogin(String login) {
        if (login == null)
            return null;
        for (int i = 0; i < this.usuarios.size(); i++) {
            if (login.equals(this.usuarios.get(i).getLogin())) {
                return this.usuarios.get(i);
            }
        }
        return null;
    }

    public Administrador getAdministrador() {
        return this.administrador;
    }

    // ---- Venues ----
    public boolean registrarVenue(Venue v) {
        if (v == null)
            return false;
        if (this.venues.contains(v))
            return false;
        this.venues.add(v);
        if (this.administrador != null) {
            this.administrador.crearVenue(v);
        }
        return true;
    }

    public boolean aprobarVenue(Venue v) {
        if (this.administrador == null || v == null)
            return false;
        boolean ok = this.administrador.aprobarVenue(v);
        return ok;
    }

    // ---- Eventos ----
    public boolean registrarEvento(Evento e) {
        if (e == null)
            return false;
        if (this.eventos.contains(e))
            return false;

        Organizador org = e.getOrganizador();
        if (org == null || !org.isAprobado()) {
            return false;
        }

        Venue v = e.getVenue();
        if (v == null) {
            return false;
        }
        if (!v.isAprobado()) {
            return false;
        }

        this.eventos.add(e);
        if (this.administrador != null) {
            this.administrador.registrarEvento(e);
        }
        return true;
    }

    public ArrayList<Evento> getEventos() {
        return new ArrayList<Evento>(this.eventos);
    }

    // ---- Transacciones ----
    public Transaccion iniciarTransaccion(Cliente comprador) {
        if (comprador == null) {
            throw new IllegalArgumentException("Comprador inválido.");
        }
        Transaccion t = new Transaccion(comprador.getLogin());
        this.transacciones.add(t);
        if (this.administrador != null) {
            this.administrador.registrarTransaccion(t);
        }
        if (comprador instanceof Comprador) {
            ((Comprador) comprador).registrarTransaccion(t);
        } else if (comprador instanceof Organizador) {
            // Un organizador también es cliente y puede comprar
            // (si compra sus propios eventos se tratarán como cortesías)
        }
        return t;
    }

    private int contarPiezasPorEventoEnTransaccion(Transaccion tx, Evento e) {
        int conteo = 0;
        ArrayList<Tiquete> lista = tx.getTiquetes();
        for (int i = 0; i < lista.size(); i++) {
            Tiquete t = lista.get(i);
            if (t instanceof TiqueteBasico) {
                if (((TiqueteBasico) t).getEvento() == e) {
                    conteo = conteo + 1;
                }
            } else if (t instanceof TiqueteMultiple) {
                TiqueteMultiple m = (TiqueteMultiple) t;
                ArrayList<TiqueteBasico> items = m.getItems();
                boolean incluye = false;
                for (int j = 0; j < items.size(); j++) {
                    if (items.get(j).getEvento() == e) {
                        incluye = true;
                        break;
                    }
                }
                if (incluye) {
                    conteo = conteo + 1;
                }
            }
        }
        return conteo;
    }

    private void aplicarPoliticaServicio(Tiquete t, String tipoEvento) {
        if (this.administrador == null)
            return;
        double p = this.administrador.obtenerPorcentajeParaTipo(tipoEvento);
        t.setPorcentajeServicio(p);
        t.recalcularPrecioFinal();
    }

    private void aplicarCortesiaSiCorresponde(Cliente comprador, Tiquete t) {
        if (!(comprador instanceof Organizador)) {
            return;
        }
        if (t instanceof TiqueteBasico) {
            Evento e = ((TiqueteBasico) t).getEvento();
            Organizador org = (Organizador) comprador;
            if (e.getOrganizador() != null && org.getLogin().equals(e.getOrganizador().getLogin())) {
                t.setExentoCobros(true);
                t.recalcularPrecioFinal();
            }
        } else if (t instanceof TiqueteMultiple) {
            // Cortesía si todos los items pertenecen a eventos del mismo organizador
            TiqueteMultiple m = (TiqueteMultiple) t;
            ArrayList<TiqueteBasico> items = m.getItems();
            if (items.isEmpty())
                return;
            boolean todosDelOrganizador = true;
            for (int i = 0; i < items.size(); i++) {
                Evento e = items.get(i).getEvento();
                if (e.getOrganizador() == null
                        || !((Organizador) comprador).getLogin().equals(e.getOrganizador().getLogin())) {
                    todosDelOrganizador = false;
                    break;
                }
            }
            if (todosDelOrganizador) {
                t.setExentoCobros(true);
                t.recalcularPrecioFinal();
            }
        }
    }

    public boolean agregarTiqueteBasico(Transaccion tx, Cliente comprador, Evento e, String nombreLocalidad,
            Integer asientoOpt) {
        if (tx == null || comprador == null || e == null || nombreLocalidad == null) {
            return false;
        }
        if (!Transaccion.ESTADO_CREADA.equals(tx.getEstado())) {
            return false;
        }

        if (e.estaCancelado() || e.estaExpirado(new Date())) {
            return false;
        }

        int piezasActuales = contarPiezasPorEventoEnTransaccion(tx, e);
        if (piezasActuales + 1 > e.getMaxTiquetes()) {
            return false;
        }

        Localidad loc = e.buscarLocalidadPorNombre(nombreLocalidad);
        if (loc == null) {
            return false;
        }

        TiqueteBasico tb;
        if (loc.esNumerada()) {
            if (asientoOpt == null) {
                return false;
            }
            int asiento = asientoOpt.intValue();
            if (asiento <= 0 || asiento > loc.getCapacidad()) {
                return false;
            }
            if (loc.estaAsientoOcupado(asiento)) {
                return false;
            }
            tb = new TiqueteNumerado(e.getFecha(), comprador.getLogin(), e, loc, asiento);
        } else {
            tb = new TiqueteBasico(e.getFecha(), comprador.getLogin(), e, loc);
        }

        aplicarPoliticaServicio(tb, e.getTipo());
        aplicarCortesiaSiCorresponde(comprador, tb);
        return tx.agregarTiquete(tb);
    }

    public boolean agregarTiqueteMultiple(Transaccion tx, Cliente comprador, TiqueteMultiple paquete) {
        if (tx == null || comprador == null || paquete == null) {
            return false;
        }
        if (!Transaccion.ESTADO_CREADA.equals(tx.getEstado())) {
            return false;
        }
        ArrayList<Evento> _evs = paquete.getEventosInvolucrados();
        for (int i = 0; i < _evs.size(); i++) {
            Evento e = _evs.get(i);

            if (e.estaCancelado() || e.estaExpirado(new Date())) {
                return false;
            }

            int piezasActuales = contarPiezasPorEventoEnTransaccion(tx, e);
            if (piezasActuales + 1 > e.getMaxTiquetes()) {
                return false;
            }
        }
        double maxP = 0.0;
        for (int i = 0; i < _evs.size(); i++) {
            double p = (this.administrador == null) ? 0.0
                    : this.administrador.obtenerPorcentajeParaTipo(_evs.get(i).getTipo());
            if (p > maxP) {
                maxP = p;
            }
        }
        paquete.setPorcentajeServicio(maxP);
        aplicarCortesiaSiCorresponde(comprador, paquete);
        paquete.recalcularPrecioFinal();
        return tx.agregarTiquete(paquete);
    }

    public boolean pagarTransaccionSaldo(Transaccion tx, Cliente comprador) {
        if (tx == null || comprador == null)
            return false;
        if (!Transaccion.ESTADO_CREADA.equals(tx.getEstado()))
            return false;

        double total = tx.calcularTotal();
        if (!comprador.debitarSaldo(total)) {
            return false;
        }

        boolean registro = registrarEmisionesDeTransaccion(tx);
        if (!registro) {
            comprador.depositarSaldo(total);
            return false;
        }

        return tx.finalizarPago("SALDO");
    }

    public boolean pagarTransaccionPasarela(Transaccion tx) {
        if (tx == null)
            return false;
        if (!Transaccion.ESTADO_CREADA.equals(tx.getEstado()))
            return false;

        boolean registro = registrarEmisionesDeTransaccion(tx);
        if (!registro) {
            return false;
        }
        return tx.finalizarPago("PASARELA");
    }

    private boolean registrarEmisionesDeTransaccion(Transaccion tx) {
        ArrayList<Tiquete> lista = tx.getTiquetes();
        if (lista.isEmpty()) {
            return true;
        }

        HashMap<Evento, HashMap<String, Integer>> demanda = new HashMap<Evento, HashMap<String, Integer>>();
        HashMap<Evento, HashMap<String, HashSet<Integer>>> asientosPorLoc = new HashMap<Evento, HashMap<String, HashSet<Integer>>>();

        Date ahora = new Date();

        for (int i = 0; i < lista.size(); i++) {
            Tiquete t = lista.get(i);

            if (t instanceof TiqueteBasico) {
                TiqueteBasico tb = (TiqueteBasico) t;
                Evento e = tb.getEvento();

                if (e.estaCancelado() || e.estaExpirado(ahora)) {
                    return false;
                }

                Localidad locRef = tb.getLocalidad();
                if (locRef == null) {
                    return false;
                }
                Localidad locReal = e.buscarLocalidadPorNombre(locRef.getNombre());
                if (locReal == null) {
                    return false;
                }

                if (tb instanceof TiqueteNumerado) {
                    int asiento = ((TiqueteNumerado) tb).getAsiento();
                    if (asiento <= 0 || asiento > locReal.getCapacidad()) {
                        return false;
                    }
                    if (locReal.estaAsientoOcupado(asiento)) {
                        return false;
                    }
                    HashMap<String, HashSet<Integer>> mapaAsientos = asientosPorLoc.get(e);
                    if (mapaAsientos == null) {
                        mapaAsientos = new HashMap<String, HashSet<Integer>>();
                        asientosPorLoc.put(e, mapaAsientos);
                    }
                    HashSet<Integer> set = mapaAsientos.get(locReal.getNombre());
                    if (set == null) {
                        set = new HashSet<Integer>();
                        mapaAsientos.put(locReal.getNombre(), set);
                    }
                    if (set.contains(asiento)) {
                        return false;
                    }
                    set.add(asiento);
                }

                HashMap<String, Integer> mapa = demanda.get(e);
                if (mapa == null) {
                    mapa = new HashMap<String, Integer>();
                    demanda.put(e, mapa);
                }
                Integer actual = mapa.get(locReal.getNombre());
                mapa.put(locReal.getNombre(), Integer.valueOf((actual == null ? 0 : actual.intValue()) + 1));

            } else if (t instanceof TiqueteMultiple) {
                TiqueteMultiple pack = (TiqueteMultiple) t;
                ArrayList<TiqueteBasico> items = pack.getItems();
                if (items.isEmpty()) {
                    return false;
                }
                for (int j = 0; j < items.size(); j++) {
                    TiqueteBasico tb = items.get(j);
                    Evento e = tb.getEvento();

                    if (e.estaCancelado() || e.estaExpirado(ahora)) {
                        return false;
                    }

                    Localidad locRef = tb.getLocalidad();
                    if (locRef == null) {
                        return false;
                    }
                    Localidad locReal = e.buscarLocalidadPorNombre(locRef.getNombre());
                    if (locReal == null) {
                        return false;
                    }

                    if (tb instanceof TiqueteNumerado) {
                        int asiento = ((TiqueteNumerado) tb).getAsiento();
                        if (asiento <= 0 || asiento > locReal.getCapacidad()) {
                            return false;
                        }
                        if (locReal.estaAsientoOcupado(asiento)) {
                            return false;
                        }
                        HashMap<String, HashSet<Integer>> mapaAsientos = asientosPorLoc.get(e);
                        if (mapaAsientos == null) {
                            mapaAsientos = new HashMap<String, HashSet<Integer>>();
                            asientosPorLoc.put(e, mapaAsientos);
                        }
                        HashSet<Integer> set = mapaAsientos.get(locReal.getNombre());
                        if (set == null) {
                            set = new HashSet<Integer>();
                            mapaAsientos.put(locReal.getNombre(), set);
                        }
                        if (set.contains(asiento)) {
                            return false;
                        }
                        set.add(asiento);
                    }

                    HashMap<String, Integer> mapa = demanda.get(e);
                    if (mapa == null) {
                        mapa = new HashMap<String, Integer>();
                        demanda.put(e, mapa);
                    }
                    Integer actual = mapa.get(locReal.getNombre());
                    mapa.put(locReal.getNombre(), Integer.valueOf((actual == null ? 0 : actual.intValue()) + 1));
                }
            }
        }

        for (Evento e : demanda.keySet()) {
            HashMap<String, Integer> mapa = demanda.get(e);
            for (String nombreLoc : mapa.keySet()) {
                Localidad locReal = e.buscarLocalidadPorNombre(nombreLoc);
                if (locReal == null) {
                    return false;
                }
                int vendidos = e.contarTiquetesDeLocalidad(locReal);
                int dem = mapa.get(nombreLoc).intValue();
                if (vendidos + dem > locReal.getCapacidad()) {
                    return false;
                }
            }
        }

        for (int i = 0; i < lista.size(); i++) {
            Tiquete t = lista.get(i);
            if (t instanceof TiqueteBasico) {
                TiqueteBasico tb = (TiqueteBasico) t;
                boolean ok = tb.getEvento().registrarEmisionTiqueteBasico(tb);
                if (!ok) {
                    return false;
                }
            } else if (t instanceof TiqueteMultiple) {
                TiqueteMultiple m = (TiqueteMultiple) t;
                ArrayList<Evento> evs = m.getEventosInvolucrados();
                for (int j = 0; j < evs.size(); j++) {
                    boolean ok = evs.get(j).registrarEmisionPaquete(m);
                    if (!ok) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    // ---- Transferencias ----
    public boolean transferirTiqueteBasico(TiqueteBasico t, Usuario actualDueno, String passwordDueno,
            String loginNuevoDueno) {
        if (t == null || actualDueno == null || passwordDueno == null || loginNuevoDueno == null) {
            return false;
        }
        if (!actualDueno.getLogin().equals(t.getTitularLogin())) {
            return false;
        }
        if (!actualDueno.autenticar(passwordDueno)) {
            return false;
        }
        Usuario receptor = buscarUsuarioPorLogin(loginNuevoDueno);
        if (!(receptor instanceof Cliente)) {
            return false;
        }
        return t.transferirA(receptor.getLogin(), true);
    }

    public boolean transferirPaquete(TiqueteMultiple paquete, Usuario actualDueno, String passwordDueno,
            String loginNuevoDueno) {
        if (paquete == null || actualDueno == null || passwordDueno == null || loginNuevoDueno == null) {
            return false;
        }
        if (!actualDueno.getLogin().equals(paquete.getTitularLogin())) {
            return false;
        }
        if (!actualDueno.autenticar(passwordDueno)) {
            return false;
        }
        Usuario receptor = buscarUsuarioPorLogin(loginNuevoDueno);
        if (!(receptor instanceof Cliente)) {
            return false;
        }
        return paquete.transferirTodoPaquete(receptor.getLogin(), true);
    }

    public boolean transferirItemDePaquete(TiqueteMultiple paquete, int indice, Usuario actualDueno,
            String passwordDueno, String loginNuevoDueno) {
        if (paquete == null || actualDueno == null || passwordDueno == null || loginNuevoDueno == null) {
            return false;
        }
        if (!actualDueno.getLogin().equals(paquete.getTitularLogin())) {
            return false;
        }
        if (!actualDueno.autenticar(passwordDueno)) {
            return false;
        }
        Usuario receptor = buscarUsuarioPorLogin(loginNuevoDueno);
        if (!(receptor instanceof Cliente)) {
            return false;
        }
        return paquete.transferirIndividual(indice, receptor.getLogin(), true);
    }

    // ---- Cancelaciones y reembolsos ----
    public boolean cancelarEventoPorAdmin(Evento e) {
        if (e == null || this.administrador == null)
            return false;
        boolean ok = this.administrador.cancelarEventoPorIrregularidad(e);
        if (!ok)
            return false;

        for (int i = 0; i < this.transacciones.size(); i++) {
            Transaccion tx = this.transacciones.get(i);
            if (!Transaccion.ESTADO_PAGADA.equals(tx.getEstado()))
                continue;

            double aReembolsar = 0.0;
            ArrayList<Tiquete> lista = tx.getTiquetes();
            for (int j = 0; j < lista.size(); j++) {
                Tiquete t = lista.get(j);
                if (t instanceof TiqueteBasico) {
                    if (((TiqueteBasico) t).getEvento() == e) {
                        double monto = this.administrador.calcularReembolsoCancelacionAdmin(t.getPrecio());
                        aReembolsar = aReembolsar + monto;
                    }
                } else if (t instanceof TiqueteMultiple) {
                    TiqueteMultiple m = (TiqueteMultiple) t;
                    ArrayList<TiqueteBasico> items = m.getItems();
                    for (int k = 0; k < items.size(); k++) {
                        if (items.get(k).getEvento() == e) {
                            double monto = this.administrador
                                    .calcularReembolsoCancelacionAdmin(items.get(k).getPrecio());
                            aReembolsar = aReembolsar + monto;
                        }
                    }
                }
            }
            if (aReembolsar > 0.0) {
                Usuario u = buscarUsuarioPorLogin(tx.getCompradorLogin());
                if (u instanceof Cliente) {
                    this.administrador.acreditarReembolso((Cliente) u, aReembolsar, "CANCELACION_ADMIN");
                }
            }
        }
        return true;
    }

    public boolean cancelarEventoPorOrganizador(Evento e) {
        if (e == null)
            return false;
        e.cancelarPorOrganizador();
        if (this.administrador == null)
            return true;

        for (int i = 0; i < this.transacciones.size(); i++) {
            Transaccion tx = this.transacciones.get(i);
            if (!Transaccion.ESTADO_PAGADA.equals(tx.getEstado()))
                continue;

            double aReembolsar = 0.0;
            ArrayList<Tiquete> lista = tx.getTiquetes();
            for (int j = 0; j < lista.size(); j++) {
                Tiquete t = lista.get(j);
                if (t instanceof TiqueteBasico && ((TiqueteBasico) t).getEvento() == e) {
                    double total = t.getPrecio();
                    double p = t.getPorcentajeServicio();
                    double base = (total - Tiquete.getCostoEmisionFijo()) / (1.0 + p);
                    if (base < 0.0)
                        base = 0.0;
                    aReembolsar = aReembolsar + base;
                } else if (t instanceof TiqueteMultiple) {
                    TiqueteMultiple m = (TiqueteMultiple) t;
                    ArrayList<TiqueteBasico> items = m.getItems();
                    for (int k = 0; k < items.size(); k++) {
                        if (items.get(k).getEvento() == e) {
                            double total = items.get(k).getPrecio();
                            double p = items.get(k).getPorcentajeServicio();
                            double base = (total - Tiquete.getCostoEmisionFijo()) / (1.0 + p);
                            if (base < 0.0)
                                base = 0.0;
                            aReembolsar = aReembolsar + base;
                        }
                    }
                }
            }
            if (aReembolsar > 0.0) {
                Usuario u = buscarUsuarioPorLogin(tx.getCompradorLogin());
                if (u instanceof Cliente) {
                    this.administrador.acreditarReembolso((Cliente) u, aReembolsar, "CANCELACION_ORGANIZADOR");
                }
            }
        }
        return true;
    }

    public ArrayList<Usuario> getUsuarios() {
        return new ArrayList<Usuario>(this.usuarios);
    }

    public ArrayList<Comprador> getCompradores() {
        ArrayList<Comprador> r = new ArrayList<Comprador>();
        for (Usuario u : this.usuarios)
            if (u instanceof Comprador)
                r.add((Comprador) u);
        return r;
    }

    public ArrayList<Organizador> getOrganizadores() {
        ArrayList<Organizador> r = new ArrayList<Organizador>();
        for (Usuario u : this.usuarios)
            if (u instanceof Organizador)
                r.add((Organizador) u);
        return r;
    }

    public ArrayList<Venue> getVenues() {
        return new ArrayList<Venue>(this.venues);
    }

    public ArrayList<Transaccion> getTransacciones() {
        return new ArrayList<Transaccion>(this.transacciones);
    }

    // -----------------------------------------------------------------
    // Marketplace de reventa
    // -----------------------------------------------------------------

    public OfertaReventa publicarOfertaReventa(Cliente vendedor, java.util.List<TiqueteBasico> tiquetes, double precio) {
        if (vendedor == null) {
            return null;
        }
        return this.marketplace.crearOferta(vendedor.getLogin(), tiquetes, precio);
    }

    public boolean cancelarOfertaReventaPorVendedor(Cliente vendedor, int idOferta) {
        if (vendedor == null) {
            return false;
        }
        return this.marketplace.cancelarOfertaPorVendedor(idOferta, vendedor.getLogin());
    }

    public boolean eliminarOfertaReventaPorAdmin(Administrador admin, int idOferta) {
        if (admin == null || admin != this.administrador) {
            return false;
        }
        return this.marketplace.cancelarOfertaPorAdministrador(idOferta, admin.getLogin());
    }

    public Contraoferta registrarContraofertaReventa(Cliente comprador, int idOferta, double precioPropuesto) {
        if (comprador == null) {
            return null;
        }
        return this.marketplace.registrarContraoferta(idOferta, comprador.getLogin(), precioPropuesto);
    }

    public boolean rechazarContraofertaReventa(Cliente vendedor, int idOferta, int idContraoferta) {
        if (vendedor == null) {
            return false;
        }
        return this.marketplace.rechazarContraofertaPorVendedor(idOferta, idContraoferta, vendedor.getLogin());
    }

    public boolean comprarOfertaReventa(Cliente comprador, int idOferta, boolean usarSaldoComprador) {
        if (comprador == null) {
            return false;
        }
        OfertaReventa oferta = this.marketplace.buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return false;
        }
        if (!oferta.estaActiva()) {
            return false;
        }
        String vendedorLogin = oferta.getVendedorLogin();
        if (vendedorLogin == null || vendedorLogin.equals(comprador.getLogin())) {
            return false;
        }
        Usuario uVendedor = buscarUsuarioPorLogin(vendedorLogin);
        if (!(uVendedor instanceof Cliente)) {
            return false;
        }
        Cliente vendedor = (Cliente) uVendedor;

        double precio = oferta.getPrecioSugerido();
        if (precio <= 0.0) {
            return false;
        }

        boolean pagoDebitado = false;
        if (usarSaldoComprador) {
            if (!comprador.debitarSaldo(precio)) {
                return false;
            }
            pagoDebitado = true;
        }

        Date ahora = new Date();
        ArrayList<TiqueteBasico> listaTiquetes = oferta.getTiquetes();
        for (int i = 0; i < listaTiquetes.size(); i++) {
            TiqueteBasico t = listaTiquetes.get(i);
            if (!vendedorLogin.equals(t.getTitularLogin())) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
            if (!t.esTransferible()) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
            if (t.estaVencido(ahora)) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
        }
        for (int i = 0; i < listaTiquetes.size(); i++) {
            TiqueteBasico t = listaTiquetes.get(i);
            boolean parcial = t.transferirA(comprador.getLogin(), true);
            if (!parcial) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
        }

        vendedor.depositarSaldo(precio);

        boolean marcado = this.marketplace.marcarVentaDirecta(idOferta, comprador.getLogin(), precio,
                usarSaldoComprador ? "SALDO" : "PASARELA");
        return marcado;
    }

    public boolean aceptarContraofertaReventa(Cliente vendedor, int idOferta, int idContraoferta,
            boolean usarSaldoComprador) {
        if (vendedor == null) {
            return false;
        }
        OfertaReventa oferta = this.marketplace.buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return false;
        }
        if (!oferta.estaActiva()) {
            return false;
        }
        if (!vendedor.getLogin().equals(oferta.getVendedorLogin())) {
            return false;
        }
        Contraoferta contra = oferta.buscarContraofertaPorId(idContraoferta);
        if (contra == null) {
            return false;
        }
        if (!Contraoferta.ESTADO_PENDIENTE.equals(contra.getEstado())) {
            return false;
        }

        Usuario uComprador = buscarUsuarioPorLogin(contra.getCompradorLogin());
        if (!(uComprador instanceof Cliente)) {
            return false;
        }
        Cliente comprador = (Cliente) uComprador;

        double precio = contra.getPrecioPropuesto();
        if (precio <= 0.0) {
            return false;
        }

        boolean pagoDebitado = false;
        if (usarSaldoComprador) {
            if (!comprador.debitarSaldo(precio)) {
                return false;
            }
            pagoDebitado = true;
        }

        Date ahora = new Date();
        ArrayList<TiqueteBasico> listaTiquetes = oferta.getTiquetes();
        for (int i = 0; i < listaTiquetes.size(); i++) {
            TiqueteBasico t = listaTiquetes.get(i);
            if (!vendedor.getLogin().equals(t.getTitularLogin())) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
            if (!t.esTransferible()) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
            if (t.estaVencido(ahora)) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
        }
        for (int i = 0; i < listaTiquetes.size(); i++) {
            TiqueteBasico t = listaTiquetes.get(i);
            boolean parcial = t.transferirA(comprador.getLogin(), true);
            if (!parcial) {
                if (pagoDebitado) comprador.depositarSaldo(precio);
                return false;
            }
        }

        vendedor.depositarSaldo(precio);

        boolean marcado = this.marketplace.marcarVentaPorContraoferta(idOferta, idContraoferta,
                comprador.getLogin(), precio, usarSaldoComprador ? "SALDO" : "PASARELA");
        return marcado;
    }

    public ArrayList<OfertaReventa> getOfertasReventaActivas() {
        return this.marketplace.getOfertasActivas();
    }

    public ArrayList<RegistroMarketplace> consultarLogMarketplace(Administrador admin) {
        if (admin == null || admin != this.administrador) {
            return new ArrayList<RegistroMarketplace>();
        }
        return this.marketplace.getRegistros();
    }
}
