package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.Test;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import tiquetes.TiqueteBasico;
import tiquetes.TiqueteMultiple;
import tiquetes.TiqueteNumerado;
import usuarios.Organizador;

public class EventoTest {

    private Date diaRelativo(int dias) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.DAY_OF_YEAR, dias);
        return c.getTime();
    }

    private Organizador nuevoOrganizador() {
        String login = "org-" + System.nanoTime();
        return new Organizador(login, "pwd", "Organizador " + login);
    }

    @Test
    void testAgregarLocalidadesRespetaCapacidadVenue() {
        Venue venue = new Venue("Estadio", "Bogotá", 100);
        venue.aprobar();

        Organizador org = nuevoOrganizador();
        Date fecha = diaRelativo(10);
        Evento evento = new Evento("Concierto", fecha, "musical", 5, org, venue);

        Localidad general = new Localidad("General", 80, 100000.0, false);
        assertTrue(evento.agregarLocalidad(general), "Debe permitir agregar localidad que cabe en el venue.");
        assertEquals(80, evento.getCapacidadTotal());

        Localidad vip = new Localidad("VIP", 30, 200000.0, true);
        assertFalse(evento.agregarLocalidad(vip), "No debe permitir sobrepasar la capacidad del venue.");
        assertEquals(80, evento.getCapacidadTotal(), "La capacidad total no debe cambiar si se rechaza la localidad.");
    }

    @Test
    void testNoPermiteLocalidadDuplicadaPorNombre() {
        Venue venue = new Venue("Arena", "Bogotá", 200);
        venue.aprobar();

        Organizador org = nuevoOrganizador();
        Date fecha = diaRelativo(15);
        Evento evento = new Evento("Show", fecha, "musical", 5, org, venue);

        Localidad general1 = new Localidad("General", 50, 50000.0, false);
        Localidad general2 = new Localidad("General", 30, 40000.0, false);

        assertTrue(evento.agregarLocalidad(general1));
        assertFalse(evento.agregarLocalidad(general2), "No debe permitir dos localidades con el mismo nombre.");
        assertEquals(1, evento.getLocalidades().size(), "Sólo debe quedar una localidad registrada.");
    }

    @Test
    void testEmisionTiqueteBasicoControlaCapacidadYNumeracion() {
        Venue venue = new Venue("Coliseo", "Bogotá", 2);
        venue.aprobar();

        Organizador org = nuevoOrganizador();
        Date fecha = diaRelativo(5);
        Evento evento = new Evento("Show", fecha, "cultural", 5, org, venue);

        Localidad palco = new Localidad("Palco", 2, 50000.0, true);
        assertTrue(evento.agregarLocalidad(palco));

        TiqueteNumerado t1 = new TiqueteNumerado(fecha, "cli1", evento, palco, 1);
        TiqueteNumerado t2 = new TiqueteNumerado(fecha, "cli2", evento, palco, 2);
        TiqueteNumerado t3 = new TiqueteNumerado(fecha, "cli3", evento, palco, 3); // fuera de capacidad

        assertTrue(evento.registrarEmisionTiqueteBasico(t1));
        assertTrue(evento.registrarEmisionTiqueteBasico(t2));
        assertFalse(evento.registrarEmisionTiqueteBasico(t3), "No debe emitir por encima de la capacidad.");

        assertEquals(2, evento.contarTiquetesDeLocalidad(palco));
        assertEquals(2, evento.contarTiquetesEmitidos());
        assertTrue(palco.estaAsientoOcupado(1));
        assertTrue(palco.estaAsientoOcupado(2));
        assertFalse(palco.estaAsientoOcupado(3));
    }

    @Test
    void testRegistrarPaqueteEsTodoONadaRespectoACapacidad() {
        Venue venue = new Venue("Arena", "Bogotá", 3);
        venue.aprobar();

        Organizador org = nuevoOrganizador();
        Date fecha = diaRelativo(3);
        Evento evento = new Evento("Festival", fecha, "deportivo", 5, org, venue);

        Localidad a = new Localidad("A", 2, 30000.0, false);
        Localidad b = new Localidad("B", 1, 40000.0, false);
        assertTrue(evento.agregarLocalidad(a));
        assertTrue(evento.agregarLocalidad(b));

        // Paquete 1: cabe exactamente
        TiqueteMultiple pack1 = new TiqueteMultiple(fecha, "cli1", 100000.0);
        TiqueteBasico t1 = new TiqueteBasico(fecha, "cli1", evento, a);
        TiqueteBasico t2 = new TiqueteBasico(fecha, "cli1", evento, a);
        TiqueteBasico t3 = new TiqueteBasico(fecha, "cli1", evento, b);
        pack1.agregarTiquete(t1);
        pack1.agregarTiquete(t2);
        pack1.agregarTiquete(t3);

        assertTrue(evento.registrarEmisionPaquete(pack1));
        assertEquals(3, evento.contarTiquetesEmitidos());
        assertEquals(1, evento.getPaquetesVendidos().size());

        // Paquete 2: ya no cabe nada más en A ni en B
        TiqueteMultiple pack2 = new TiqueteMultiple(fecha, "cli2", 100000.0);
        TiqueteBasico t4 = new TiqueteBasico(fecha, "cli2", evento, a);
        TiqueteBasico t5 = new TiqueteBasico(fecha, "cli2", evento, b);
        pack2.agregarTiquete(t4);
        pack2.agregarTiquete(t5);

        assertFalse(evento.registrarEmisionPaquete(pack2), "No debe registrar un paquete que exceda la capacidad.");
        assertEquals(3, evento.contarTiquetesEmitidos(), "No deben agregarse tiquetes del segundo paquete.");
        assertEquals(1, evento.getPaquetesVendidos().size());
    }

    @Test
    void testExpiracionYCancelacion() {
        Venue venue = new Venue("Teatro", "Bogotá", 50);
        venue.aprobar();
        Organizador org = nuevoOrganizador();

        Date pasada = diaRelativo(-1);
        Date futura = diaRelativo(2);

        Evento pasado = new Evento("Pasado", pasada, "musical", 5, org, venue);
        Evento futuro = new Evento("Futuro", futura, "musical", 5, org, venue);

        assertTrue(pasado.estaExpirado(new Date()), "Evento con fecha en el pasado debe estar expirado.");
        assertFalse(futuro.estaExpirado(new Date()), "Evento futuro no debe estar expirado.");

        assertFalse(futuro.estaCancelado());
        futuro.cancelarPorAdmin();
        assertTrue(futuro.estaCancelado(), "Un evento cancelado por admin debe reportarse como cancelado.");
    }

    @Test
    void testAsignarVenueRequiereAprobacionYFechaDisponible() {
        Organizador org = nuevoOrganizador();
        Date fecha = diaRelativo(10);

        Evento eventoSinVenue = new Evento("Concierto", fecha, "musical", 5, org);
        Localidad general = new Localidad("General", 100, 50000.0, false);
        assertTrue(eventoSinVenue.agregarLocalidad(general));

        Venue venueNoAprobado = new Venue("Teatro", "Bogotá", 200);

        // Sin aprobar, no debería asignar
        assertFalse(eventoSinVenue.asignarVenue(venueNoAprobado));
        assertNull(eventoSinVenue.getVenue());

        // Aprobamos y ahora sí debe poder
        venueNoAprobado.aprobar();
        assertTrue(eventoSinVenue.asignarVenue(venueNoAprobado));
        assertEquals(venueNoAprobado, eventoSinVenue.getVenue());

        // Otro evento en la misma fecha y mismo venue no debe poderse agendar
        Evento otroEventoMismoDia = new Evento("Otro", fecha, "cultural", 5, org);
        assertFalse(otroEventoMismoDia.asignarVenue(venueNoAprobado),
                "No debe poderse agendar otro evento en la misma fecha en el mismo venue.");
    }
}
