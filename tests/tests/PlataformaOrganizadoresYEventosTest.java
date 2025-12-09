package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.Test;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import sistema.Plataforma;
import usuarios.Administrador;
import usuarios.Organizador;

public class PlataformaOrganizadoresYEventosTest {

    private Date diaRelativo(int dias) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.DAY_OF_YEAR, dias);
        return c.getTime();
    }

    @Test
    void testRegistrarEventoRequiereOrganizadorAprobado() {
        Plataforma plataforma = new Plataforma();
        Administrador admin = new Administrador("admin-" + System.nanoTime(), "pwd", "Admin");
        assertTrue(plataforma.registrarAdministrador(admin));

        Venue venue = new Venue("Estadio", "Bogotá", 100);
        assertTrue(plataforma.registrarVenue(venue));
        assertTrue(plataforma.aprobarVenue(venue));

        Organizador orgNoAprobado = new Organizador("org-" + System.nanoTime(), "pwd", "Org");
        assertTrue(plataforma.registrarOrganizador(orgNoAprobado));
        // NO se aprueba al organizador

        Date fecha = diaRelativo(5);
        Evento evento = new Evento("Concierto", fecha, "musical", 5, orgNoAprobado, venue);
        Localidad general = new Localidad("General", 50, 10000.0, false);
        assertTrue(evento.agregarLocalidad(general));

        assertFalse(plataforma.registrarEvento(evento),
                "No debe registrar eventos de organizadores no aprobados.");
    }

    @Test
    void testRegistrarEventoRequiereVenueAsignadoYAprobado() {
        Plataforma plataforma = new Plataforma();
        Administrador admin = new Administrador("admin-" + System.nanoTime(), "pwd", "Admin");
        assertTrue(plataforma.registrarAdministrador(admin));

        Organizador org = new Organizador("org-" + System.nanoTime(), "pwd", "Org");
        assertTrue(plataforma.registrarOrganizador(org));
        assertTrue(plataforma.aprobarOrganizador(org));

        Venue venueNoAprobado = new Venue("Estadio", "Bogotá", 100);
        assertTrue(plataforma.registrarVenue(venueNoAprobado));
        // NO se aprueba el venue

        Date fecha = diaRelativo(5);
        Evento evento = new Evento("Concierto sin venue", fecha, "musical", 5, org);
        Localidad general = new Localidad("General", 50, 10000.0, false);
        assertTrue(evento.agregarLocalidad(general));

        assertNull(evento.getVenue(), "El evento inicialmente no tiene venue asignado.");
        assertFalse(evento.asignarVenue(venueNoAprobado),
                "No debe poder asignar un venue no aprobado.");
        assertFalse(plataforma.registrarEvento(evento),
                "No debe registrar evento sin venue aprobado.");
    }

    @Test
    void testAsignarVenueAprobadoRespetaCapacidad() {
        Plataforma plataforma = new Plataforma();
        Administrador admin = new Administrador("admin-" + System.nanoTime(), "pwd", "Admin");
        assertTrue(plataforma.registrarAdministrador(admin));

        Venue venue = new Venue("Arena", "Bogotá", 100);
        assertTrue(plataforma.registrarVenue(venue));
        assertTrue(plataforma.aprobarVenue(venue));

        Organizador org = new Organizador("org-" + System.nanoTime(), "pwd", "Org");
        assertTrue(plataforma.registrarOrganizador(org));
        assertTrue(plataforma.aprobarOrganizador(org));

        Date fecha = diaRelativo(10);
        Evento evento = new Evento("Festival", fecha, "musical", 5, org);

        Localidad a = new Localidad("A", 60, 50000.0, false);
        Localidad b = new Localidad("B", 50, 60000.0, false);
        assertTrue(evento.agregarLocalidad(a));
        assertTrue(evento.agregarLocalidad(b));
        assertEquals(110, evento.getCapacidadTotal());

        assertFalse(evento.asignarVenue(venue),
                "No debe asignarse un venue cuya capacidad es menor que la capacidad total del evento.");
        assertNull(evento.getVenue(), "El venue no debe quedar asignado si la capacidad es insuficiente.");
    }
}
