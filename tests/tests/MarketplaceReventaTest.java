package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.Test;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import marketplace.Contraoferta;
import marketplace.MarketplaceReventa;
import marketplace.OfertaReventa;
import marketplace.RegistroMarketplace;
import tiquetes.TiqueteBasico;
import usuarios.Organizador;

public class MarketplaceReventaTest {

    private Date diaRelativo(int dias) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.DAY_OF_YEAR, dias);
        return c.getTime();
    }

    private Evento construirEventoFuturo() {
        Venue v = new Venue("Estadio", "Bogotá", 100);
        v.aprobar();
        Organizador org = new Organizador("org-mp-" + System.nanoTime(), "pwd", "Org MP");
        Date fecha = diaRelativo(5);
        Evento e = new Evento("Concierto", fecha, "musical", 5, org, v);
        Localidad loc = new Localidad("General", 100, 10000.0, false);
        e.agregarLocalidad(loc);
        return e;
    }

    @Test
    void testCrearOfertaValidaYNoPermiteRepetirMismoTiquete() {
        MarketplaceReventa mp = new MarketplaceReventa();
        Evento e = construirEventoFuturo();
        Localidad loc = e.buscarLocalidadPorNombre("General");
        Date fecha = e.getFecha();

        TiqueteBasico t1 = new TiqueteBasico(fecha, "v1", e, loc);

        OfertaReventa o1 = mp.crearOferta("v1", Arrays.asList(t1), 50000.0);
        assertNotNull(o1, "La primera oferta debe crearse.");
        assertEquals(1, mp.getOfertasActivas().size());

        OfertaReventa o2 = mp.crearOferta("v1", Arrays.asList(t1), 60000.0);
        assertNull(o2, "No se debe poder publicar otra oferta activa para el mismo tiquete.");
    }

    @Test
    void testCancelarOfertaPorVendedorYAdmin() {
        MarketplaceReventa mp = new MarketplaceReventa();
        Evento e = construirEventoFuturo();
        Localidad loc = e.buscarLocalidadPorNombre("General");
        TiqueteBasico t1 = new TiqueteBasico(e.getFecha(), "v1", e, loc);

        OfertaReventa o = mp.crearOferta("v1", Arrays.asList(t1), 40000.0);
        assertNotNull(o);

        assertTrue(mp.cancelarOfertaPorVendedor(o.getId(), "v1"));
        assertFalse(o.estaActiva());
        assertEquals(0, mp.getOfertasActivas().size());

        // Nueva oferta para probar admin
        OfertaReventa o2 = mp.crearOferta("v1", Arrays.asList(t1), 40000.0);
        assertTrue(mp.cancelarOfertaPorAdministrador(o2.getId(), "admin"));
        assertFalse(o2.estaActiva());
    }

    @Test
    void testRegistrarYRechazarContraoferta() {
        MarketplaceReventa mp = new MarketplaceReventa();
        Evento e = construirEventoFuturo();
        Localidad loc = e.buscarLocalidadPorNombre("General");
        TiqueteBasico t1 = new TiqueteBasico(e.getFecha(), "v1", e, loc);

        OfertaReventa o = mp.crearOferta("v1", Arrays.asList(t1), 50000.0);
        assertNotNull(o);

        Contraoferta c = mp.registrarContraoferta(o.getId(), "comp1", 45000.0);
        assertNotNull(c);
        assertEquals(Contraoferta.ESTADO_PENDIENTE, c.getEstado());

        assertTrue(mp.rechazarContraofertaPorVendedor(o.getId(), c.getId(), "v1"));
        assertEquals(Contraoferta.ESTADO_RECHAZADA, c.getEstado());
    }

    @Test
    void testMarcarVentaDirectaYPorContraoferta() {
        MarketplaceReventa mp = new MarketplaceReventa();
        Evento e = construirEventoFuturo();
        Localidad loc = e.buscarLocalidadPorNombre("General");
        TiqueteBasico t1 = new TiqueteBasico(e.getFecha(), "v1", e, loc);

        OfertaReventa o = mp.crearOferta("v1", Arrays.asList(t1), 50000.0);
        assertTrue(mp.marcarVentaDirecta(o.getId(), "comp1", 50000.0, "SALDO"));
        assertFalse(o.estaActiva());
        assertEquals(OfertaReventa.ESTADO_VENDIDA, o.getEstado());

        // Nueva oferta con contraofertas
        TiqueteBasico t2 = new TiqueteBasico(e.getFecha(), "v1", e, loc);
        OfertaReventa o2 = mp.crearOferta("v1", Arrays.asList(t2), 60000.0);
        Contraoferta c1 = mp.registrarContraoferta(o2.getId(), "c1", 55000.0);
        Contraoferta c2 = mp.registrarContraoferta(o2.getId(), "c2", 54000.0);

        assertTrue(mp.marcarVentaPorContraoferta(o2.getId(), c1.getId(), "c1", 55000.0, "PASARELA"));
        assertEquals(Contraoferta.ESTADO_ACEPTADA, c1.getEstado());
        assertEquals(Contraoferta.ESTADO_RECHAZADA, c2.getEstado());
        assertEquals(OfertaReventa.ESTADO_VENDIDA, o2.getEstado());

        // Debe haberse registrado algo en el log
        assertFalse(mp.getRegistros().isEmpty(), "El log del marketplace no debe estar vacío.");
        RegistroMarketplace reg = mp.getRegistros().get(mp.getRegistros().size() - 1);
        assertNotNull(reg.getTipo());
        assertNotNull(reg.getDescripcion());
    }
}
