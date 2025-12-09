package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import sistema.Plataforma;
import transacciones.Transaccion;
import usuarios.Administrador;
import usuarios.Comprador;
import usuarios.Organizador;

public class CancelacionesYReembolsosIntegracionTest {

    private Plataforma plataforma;
    private Administrador admin;
    private Organizador organizador;
    private Venue venue;
    private Evento evento;
    private Localidad locGeneral;
    private Comprador c1;
    private Comprador c2;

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
    void prepararEscenario() {
        plataforma = new Plataforma();
        admin = new Administrador(nuevoLogin("admin"), "pwd", "Admin");
        assertTrue(plataforma.registrarAdministrador(admin));

        // Políticas
        admin.setCostoEmisionFijo(1000.0);
        admin.setPorcentajeServicioMusical(0.1);

        venue = new Venue("Estadio", "Bogotá", 100);
        assertTrue(plataforma.registrarVenue(venue));
        assertTrue(plataforma.aprobarVenue(venue));

        organizador = new Organizador(nuevoLogin("org"), "pwd", "Org");
        assertTrue(plataforma.registrarOrganizador(organizador));
        assertTrue(plataforma.aprobarOrganizador(organizador));

        Date fecha = diaRelativo(5);
        evento = new Evento("Concierto", fecha, "musical", 5, organizador, venue);

        locGeneral = new Localidad("General", 50, 10000.0, false);
        assertTrue(evento.agregarLocalidad(locGeneral));
        assertTrue(plataforma.registrarEvento(evento));

        c1 = new Comprador(nuevoLogin("cli1"), "pwd", "Cliente 1");
        c2 = new Comprador(nuevoLogin("cli2"), "pwd", "Cliente 2");
        assertTrue(plataforma.registrarComprador(c1));
        assertTrue(plataforma.registrarComprador(c2));

        // Cada uno compra un tiquete (pagan con saldo)
        c1.depositarSaldo(200000.0);
        c2.depositarSaldo(200000.0);

        Transaccion tx1 = plataforma.iniciarTransaccion(c1);
        assertTrue(plataforma.agregarTiqueteBasico(tx1, c1, evento, locGeneral.getNombre(), null));
        assertTrue(plataforma.pagarTransaccionSaldo(tx1, c1));

        Transaccion tx2 = plataforma.iniciarTransaccion(c2);
        assertTrue(plataforma.agregarTiqueteBasico(tx2, c2, evento, locGeneral.getNombre(), null));
        assertTrue(plataforma.pagarTransaccionSaldo(tx2, c2));
    }

    @Test
    void testCancelarEventoPorAdminReembolsaPrecioMenosEmision() {
        // Cada tiquete costó: base 10000 + servicio 10% (1000) + emision 1000 = 12000
        // Reembolso admin: precio - emision = 12000 - 1000 = 11000

        double saldo1Antes = c1.getSaldoVirtual();
        double saldo2Antes = c2.getSaldoVirtual();

        assertTrue(plataforma.cancelarEventoPorAdmin(evento));

        double saldo1Despues = c1.getSaldoVirtual();
        double saldo2Despues = c2.getSaldoVirtual();

        assertEquals(saldo1Antes + 11000.0, saldo1Despues, 0.0001);
        assertEquals(saldo2Antes + 11000.0, saldo2Despues, 0.0001);
        assertTrue(evento.estaCancelado());
        assertTrue(admin.esEventoCancelado(evento));
    }

    @Test
    void testCancelarEventoPorAdminNoReembolsaDosVeces() {
        double saldo1Inicial = c1.getSaldoVirtual();
        double saldo2Inicial = c2.getSaldoVirtual();

        assertTrue(plataforma.cancelarEventoPorAdmin(evento));

        double saldo1TrasPrimera = c1.getSaldoVirtual();
        double saldo2TrasPrimera = c2.getSaldoVirtual();

        assertEquals(saldo1Inicial + 11000.0, saldo1TrasPrimera, 0.0001);
        assertEquals(saldo2Inicial + 11000.0, saldo2TrasPrimera, 0.0001);

        // Segunda cancelación: el admin ya marcó el evento como cancelado,
        // no debe volver a reembolsar.
        assertFalse(plataforma.cancelarEventoPorAdmin(evento));

        double saldo1TrasSegunda = c1.getSaldoVirtual();
        double saldo2TrasSegunda = c2.getSaldoVirtual();

        assertEquals(saldo1TrasPrimera, saldo1TrasSegunda, 0.0001);
        assertEquals(saldo2TrasPrimera, saldo2TrasSegunda, 0.0001);
    }

    @Test
    void testCancelarEventoPorOrganizadorReembolsaBase() {
        // Reembolso organizador: base = (total - emision)/(1+p) = (12000-1000)/1.1 = 10000

        double saldo1Antes = c1.getSaldoVirtual();
        double saldo2Antes = c2.getSaldoVirtual();

        assertTrue(plataforma.cancelarEventoPorOrganizador(evento));

        double saldo1Despues = c1.getSaldoVirtual();
        double saldo2Despues = c2.getSaldoVirtual();

        assertEquals(saldo1Antes + 10000.0, saldo1Despues, 0.0001);
        assertEquals(saldo2Antes + 10000.0, saldo2Despues, 0.0001);
        assertTrue(evento.estaCancelado());
    }
}
