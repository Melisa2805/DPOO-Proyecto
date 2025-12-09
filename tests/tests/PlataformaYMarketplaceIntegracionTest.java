package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import marketplace.Contraoferta;
import marketplace.OfertaReventa;
import sistema.Plataforma;
import tiquetes.TiqueteBasico;
import transacciones.Transaccion;
import usuarios.Administrador;
import usuarios.Comprador;
import usuarios.Organizador;

public class PlataformaYMarketplaceIntegracionTest {

    private Plataforma plataforma;
    private Administrador admin;
    private Organizador organizador;
    private Venue venue;
    private Evento evento;
    private Localidad locGeneral;
    private Localidad locVip;
    private Comprador comprador1;
    private Comprador comprador2;

    private Date diaRelativo(int dias) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.DAY_OF_YEAR, dias);
        return c.getTime();
    }

    private String nuevoLogin(String prefijo) {
        return prefijo + "-" + System.nanoTime();
    }

    @BeforeEach
    void setUp() {
        plataforma = new Plataforma();

        admin = new Administrador(nuevoLogin("admin"), "pwd", "Admin");
        assertTrue(plataforma.registrarAdministrador(admin));

        // Políticas de servicio
        admin.setCostoEmisionFijo(1000.0);
        admin.setPorcentajeServicioMusical(0.1);

        venue = new Venue("Estadio Integración", "Bogotá", 200);
        assertTrue(plataforma.registrarVenue(venue));
        assertTrue(plataforma.aprobarVenue(venue));

        organizador = new Organizador(nuevoLogin("org"), "pwd", "Organizador");
        assertTrue(plataforma.registrarOrganizador(organizador));
        assertTrue(plataforma.aprobarOrganizador(organizador));

        Date fecha = diaRelativo(7);
        evento = new Evento("Concierto Integración", fecha, "musical", 5, organizador, venue);

        locGeneral = new Localidad("General", 100, 10000.0, false);
        locVip = new Localidad("VIP", 20, 20000.0, true);

        assertTrue(evento.agregarLocalidad(locGeneral));
        assertTrue(evento.agregarLocalidad(locVip));

        assertTrue(plataforma.registrarEvento(evento));

        comprador1 = new Comprador(nuevoLogin("cli1"), "pwd", "Cliente Uno");
        comprador2 = new Comprador(nuevoLogin("cli2"), "pwd", "Cliente Dos");
        assertTrue(plataforma.registrarComprador(comprador1));
        assertTrue(plataforma.registrarComprador(comprador2));
    }

    @Test
    void testFlujoCompraConSaldoActualizaEstadoYSaldos() {
        comprador1.depositarSaldo(500000.0);

        Transaccion tx = plataforma.iniciarTransaccion(comprador1);
        assertEquals(Transaccion.ESTADO_CREADA, tx.getEstado());

        assertTrue(plataforma.agregarTiqueteBasico(tx, comprador1, evento, locGeneral.getNombre(), null));
        assertTrue(plataforma.agregarTiqueteBasico(tx, comprador1, evento, locGeneral.getNombre(), null));

        assertTrue(plataforma.pagarTransaccionSaldo(tx, comprador1));

        assertEquals(Transaccion.ESTADO_PAGADA, tx.getEstado());
        assertEquals(1, plataforma.getTransacciones().size());
        assertEquals(1, admin.getTransacciones().size());

        // El evento debe tener al menos 2 tiquetes emitidos
        assertEquals(2, evento.contarTiquetesEmitidos());

        double restante = comprador1.getSaldoVirtual();
        assertTrue(restante < 500000.0);
        assertEquals(500000.0 - tx.getTotalPagado(), restante, 0.0001);
    }

    @Test
    void testNoPermiteAgregarTiqueteDeEventoExpirado() {
        Date pasada = diaRelativo(-2);
        Evento ePasado = new Evento("Pasado", pasada, "musical", 5, organizador, venue);
        Localidad locP = new Localidad("L1", 10, 8000.0, false);
        assertTrue(ePasado.agregarLocalidad(locP));

        Transaccion tx = plataforma.iniciarTransaccion(comprador1);
        boolean ok = plataforma.agregarTiqueteBasico(tx, comprador1, ePasado, "L1", null);
        assertFalse(ok, "No debe permitir agregar tiquete de evento expirado.");
    }

    @Test
    void testFlujoMarketplaceVentaDirectaConSaldo() {
        // 1. El vendedor compra un tiquete
        comprador1.depositarSaldo(200000.0);
        Transaccion tx = plataforma.iniciarTransaccion(comprador1);
        assertTrue(plataforma.agregarTiqueteBasico(tx, comprador1, evento, locGeneral.getNombre(), null));
        assertTrue(plataforma.pagarTransaccionSaldo(tx, comprador1));

        // Obtenemos el tiquete emitido (del evento)
        ArrayList<TiqueteBasico> tiqsEvento = evento.getTiquetes();
        assertFalse(tiqsEvento.isEmpty());
        TiqueteBasico tiqVendedor = null;
        int i = 0;
        while (i < tiqsEvento.size() && tiqVendedor == null) {
            TiqueteBasico t = tiqsEvento.get(i);
            if (comprador1.getLogin().equals(t.getTitularLogin())) {
                tiqVendedor = t;
            }
            i = i + 1;
        }
        assertNotNull(tiqVendedor, "Debe existir un tiquete con el titular vendedor.");

        // 2. Se publica la oferta de reventa
        double precioReventa = 80000.0;
        ArrayList<TiqueteBasico> listaVenta = new ArrayList<>();
        listaVenta.add(tiqVendedor);
        OfertaReventa oferta = plataforma.publicarOfertaReventa(comprador1, listaVenta, precioReventa);
        assertNotNull(oferta);

        // 3. El comprador 2 tiene saldo suficiente y compra vía saldo
        comprador2.depositarSaldo(precioReventa);
        double saldoVendedorAntes = comprador1.getSaldoVirtual();

        assertTrue(plataforma.comprarOfertaReventa(comprador2, oferta.getId(), true),
                "La compra directa en el marketplace debe poder realizarse.");

        // El tiquete debe pertenecer ahora al comprador2
        assertEquals(comprador2.getLogin(), tiqVendedor.getTitularLogin());

        // El saldo del vendedor debe aumentar en el precio de reventa
        assertEquals(saldoVendedorAntes + precioReventa, comprador1.getSaldoVirtual(), 0.0001);

        // El comprador2 debe haber gastado todo su saldo
        assertEquals(0.0, comprador2.getSaldoVirtual(), 0.0001);

        // La oferta debe dejar de estar activa
        assertTrue(plataforma.getOfertasReventaActivas().isEmpty());
    }

    @Test
    void testFlujoMarketplaceContraofertaAceptada() {
        // Vendedor compra un tiquete
        comprador1.depositarSaldo(200000.0);
        Transaccion tx = plataforma.iniciarTransaccion(comprador1);
        assertTrue(plataforma.agregarTiqueteBasico(tx, comprador1, evento, locGeneral.getNombre(), null));
        assertTrue(plataforma.pagarTransaccionSaldo(tx, comprador1));

        ArrayList<TiqueteBasico> tiqs = evento.getTiquetes();
        TiqueteBasico tiqVendedor = null;
        int i = 0;
        while (i < tiqs.size() && tiqVendedor == null) {
            TiqueteBasico t = tiqs.get(i);
            if (comprador1.getLogin().equals(t.getTitularLogin())) {
                tiqVendedor = t;
            }
            i = i + 1;
        }
        assertNotNull(tiqVendedor);

        ArrayList<TiqueteBasico> lista = new ArrayList<>();
        lista.add(tiqVendedor);
        OfertaReventa oferta = plataforma.publicarOfertaReventa(comprador1, lista, 90000.0);
        assertNotNull(oferta);

        // Dos compradores potenciales, uno será aceptado
        Comprador comprador3 = new Comprador(nuevoLogin("cli3"), "pwd", "Cliente Tres");
        assertTrue(plataforma.registrarComprador(comprador3));

        comprador2.depositarSaldo(70000.0);
        comprador3.depositarSaldo(80000.0);

        Contraoferta c1 = plataforma.registrarContraofertaReventa(comprador2, oferta.getId(), 70000.0);
        Contraoferta c2 = plataforma.registrarContraofertaReventa(comprador3, oferta.getId(), 80000.0);

        assertNotNull(c1);
        assertNotNull(c2);

        double saldoVendedorAntes = comprador1.getSaldoVirtual();
        double saldoComprador3Antes = comprador3.getSaldoVirtual();

        assertTrue(plataforma.aceptarContraofertaReventa(comprador1, oferta.getId(), c2.getId(), true),
                "El vendedor debe poder aceptar una contraoferta usando saldo del comprador.");

        // Oferta vendida
        assertEquals(OfertaReventa.ESTADO_VENDIDA, oferta.getEstado());

        // Contraoferta aceptada y la otra rechazada
        assertEquals(Contraoferta.ESTADO_ACEPTADA, c2.getEstado());
        assertEquals(Contraoferta.ESTADO_RECHAZADA, c1.getEstado());

        // Saldos: vendedor +precio; comprador3 -precio; comprador2 sin cambios
        assertEquals(saldoVendedorAntes + c2.getPrecioPropuesto(), comprador1.getSaldoVirtual(), 0.0001);
        assertEquals(saldoComprador3Antes - c2.getPrecioPropuesto(), comprador3.getSaldoVirtual(), 0.0001);
        assertEquals(70000.0, comprador2.getSaldoVirtual(), 0.0001);

        // Titular del tiquete: comprador3
        assertEquals(comprador3.getLogin(), tiqVendedor.getTitularLogin());
    }
}
