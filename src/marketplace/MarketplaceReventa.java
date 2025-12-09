package marketplace;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;

import tiquetes.TiqueteBasico;

public class MarketplaceReventa implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ArrayList<OfertaReventa> ofertas;
    private final ArrayList<RegistroMarketplace> registros;

    public MarketplaceReventa() {
        this.ofertas = new ArrayList<OfertaReventa>();
        this.registros = new ArrayList<RegistroMarketplace>();
    }

    // ---------------------------------------------------------------
    // Creación y administración de ofertas
    // ---------------------------------------------------------------

    public OfertaReventa crearOferta(String vendedorLogin, java.util.List<TiqueteBasico> tiquetes, double precio) {
        if (vendedorLogin == null || vendedorLogin.trim().isEmpty()) {
            return null;
        }
        if (tiquetes == null || tiquetes.isEmpty()) {
            return null;
        }
        if (precio <= 0.0) {
            return null;
        }

        ArrayList<TiqueteBasico> copia = new ArrayList<TiqueteBasico>();
        Date ahora = new Date();

        for (int i = 0; i < tiquetes.size(); i++) {
            TiqueteBasico t = tiquetes.get(i);
            if (t == null) {
                return null;
            }
            if (!vendedorLogin.equals(t.getTitularLogin())) {
                return null;
            }
            if (!t.esTransferible()) {
                // Incluye el caso en que el tiquete haga parte de un paquete Deluxe.
                return null;
            }
            if (t.estaVencido(ahora)) {
                return null;
            }
            if (hayOfertaActivaParaTiquete(t.getIdUnico())) {
                return null;
            }
            copia.add(t);
        }

        OfertaReventa oferta = new OfertaReventa(vendedorLogin, copia, precio);
        this.ofertas.add(oferta);
        registrar("OFERTA_CREADA",
                "Oferta " + oferta.getId() + " publicada por " + vendedorLogin + " con "
                        + copia.size() + " tiquetes, precio sugerido " + precio);
        return oferta;
    }

    public boolean cancelarOfertaPorVendedor(int idOferta, String vendedorLogin) {
        OfertaReventa oferta = buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return false;
        }
        if (!oferta.estaActiva()) {
            return false;
        }
        if (vendedorLogin == null || !vendedorLogin.equals(oferta.getVendedorLogin())) {
            return false;
        }
        oferta.marcarEliminadaPorVendedor();
        registrar("OFERTA_ELIMINADA_VENDEDOR",
                "Oferta " + idOferta + " eliminada por el vendedor " + vendedorLogin);
        return true;
    }

    public boolean cancelarOfertaPorAdministrador(int idOferta, String adminLogin) {
        OfertaReventa oferta = buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return false;
        }
        if (!oferta.estaActiva()) {
            return false;
        }
        oferta.marcarEliminadaPorAdmin();
        registrar("OFERTA_ELIMINADA_ADMIN",
                "Oferta " + idOferta + " eliminada por el administrador "
                        + (adminLogin != null ? adminLogin : ""));
        return true;
    }

    // ---------------------------------------------------------------
    // Contraofertas
    // ---------------------------------------------------------------

    public Contraoferta registrarContraoferta(int idOferta, String compradorLogin, double precioPropuesto) {
        OfertaReventa oferta = buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return null;
        }
        if (!oferta.estaActiva()) {
            return null;
        }
        if (compradorLogin == null || compradorLogin.trim().isEmpty()) {
            return null;
        }
        if (precioPropuesto <= 0.0) {
            return null;
        }
        if (compradorLogin.equals(oferta.getVendedorLogin())) {
            // No tiene sentido contraofertar sobre la propia oferta.
            return null;
        }
        Contraoferta contra = new Contraoferta(idOferta, compradorLogin, precioPropuesto);
        oferta.agregarContraoferta(contra);
        registrar("CONTRAOFERTA_CREADA",
                "Contraoferta " + contra.getId() + " sobre oferta " + idOferta
                        + " por " + compradorLogin + " con precio " + precioPropuesto);
        return contra;
    }

    public boolean rechazarContraofertaPorVendedor(int idOferta, int idContraoferta, String vendedorLogin) {
        OfertaReventa oferta = buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return false;
        }
        if (!oferta.estaActiva()) {
            return false;
        }
        if (vendedorLogin == null || !vendedorLogin.equals(oferta.getVendedorLogin())) {
            return false;
        }
        Contraoferta c = oferta.buscarContraofertaPorId(idContraoferta);
        if (c == null) {
            return false;
        }
        boolean ok = c.rechazar();
        if (ok) {
            registrar("CONTRAOFERTA_RECHAZADA",
                    "Contraoferta " + idContraoferta + " rechazada por el vendedor "
                            + vendedorLogin + " en oferta " + idOferta);
        }
        return ok;
    }

    public boolean marcarVentaDirecta(int idOferta, String compradorLogin, double precioFinal, String medioPago) {
        OfertaReventa oferta = buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return false;
        }
        if (!oferta.estaActiva()) {
            return false;
        }
        if (compradorLogin == null || compradorLogin.trim().isEmpty()) {
            return false;
        }
        oferta.marcarVendida();
        registrar("VENTA_DIRECTA",
                "Oferta " + idOferta + " vendida directamente a " + compradorLogin
                        + " por " + precioFinal + " mediante " + medioPago);
        return true;
    }

    public boolean marcarVentaPorContraoferta(int idOferta, int idContraoferta,
            String compradorLogin, double precioFinal, String medioPago) {
        OfertaReventa oferta = buscarOfertaPorId(idOferta);
        if (oferta == null) {
            return false;
        }
        if (!oferta.estaActiva()) {
            return false;
        }
        Contraoferta seleccionada = oferta.buscarContraofertaPorId(idContraoferta);
        if (seleccionada == null) {
            return false;
        }
        if (!Contraoferta.ESTADO_PENDIENTE.equals(seleccionada.getEstado())) {
            return false;
        }
        seleccionada.aceptar();
        ArrayList<Contraoferta> todas = oferta.getContraofertas();
        for (int i = 0; i < todas.size(); i++) {
            Contraoferta c = todas.get(i);
            if (c.getId() != idContraoferta
                    && Contraoferta.ESTADO_PENDIENTE.equals(c.getEstado())) {
                c.rechazar();
                registrar("CONTRAOFERTA_RECHAZADA",
                        "Contraoferta " + c.getId()
                                + " rechazada automáticamente al aceptar "
                                + idContraoferta + " en oferta " + idOferta);
            }
        }
        oferta.marcarVendida();
        registrar("CONTRAOFERTA_ACEPTADA",
                "Contraoferta " + idContraoferta + " aceptada para oferta "
                        + idOferta + " con comprador " + compradorLogin
                        + ", precio " + precioFinal + " mediante " + medioPago);
        registrar("VENTA_POR_CONTRAOFERTA",
                "Venta ejecutada por contraoferta " + idContraoferta
                        + " en oferta " + idOferta);
        return true;
    }

    // ---------------------------------------------------------------
    // Consultas
    // ---------------------------------------------------------------

    public OfertaReventa buscarOfertaPorId(int idOferta) {
        for (int i = 0; i < this.ofertas.size(); i++) {
            OfertaReventa o = this.ofertas.get(i);
            if (o.getId() == idOferta) {
                return o;
            }
        }
        return null;
    }

    public ArrayList<OfertaReventa> getOfertasActivas() {
        ArrayList<OfertaReventa> res = new ArrayList<OfertaReventa>();
        for (int i = 0; i < this.ofertas.size(); i++) {
            OfertaReventa o = this.ofertas.get(i);
            if (o.estaActiva()) {
                res.add(o);
            }
        }
        return res;
    }

    public ArrayList<OfertaReventa> getTodasLasOfertas() {
        return new ArrayList<OfertaReventa>(this.ofertas);
    }

    public ArrayList<RegistroMarketplace> getRegistros() {
        return new ArrayList<RegistroMarketplace>(this.registros);
    }

    private boolean hayOfertaActivaParaTiquete(int idTiquete) {
        for (int i = 0; i < this.ofertas.size(); i++) {
            OfertaReventa o = this.ofertas.get(i);
            if (!o.estaActiva()) {
                continue;
            }
            ArrayList<TiqueteBasico> ts = o.getTiquetes();
            for (int j = 0; j < ts.size(); j++) {
                TiqueteBasico t = ts.get(j);
                if (t.getIdUnico() == idTiquete) {
                    return true;
                }
            }
        }
        return false;
    }

    private void registrar(String tipo, String descripcion) {
        this.registros.add(new RegistroMarketplace(tipo, descripcion));
    }
}
