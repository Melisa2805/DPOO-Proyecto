package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.Test;

import eventos.Evento;
import eventos.Venue;
import usuarios.Organizador;

public class VenueTest {

    private Date diaRelativo(int dias) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.DAY_OF_YEAR, dias);
        return c.getTime();
    }

    private Organizador nuevoOrganizador() {
        String login = "org-venue-" + System.nanoTime();
        return new Organizador(login, "pwd", "Org Venue " + login);
    }

    @Test
    void testFechaDisponibleIgnoraEventosCancelados() {
        Venue venue = new Venue("Coliseo", "Bogotá", 100);
        venue.aprobar();
        Organizador org = nuevoOrganizador();

        Date fecha = diaRelativo(5);
        Evento e = new Evento("Evento", fecha, "musical", 5, org, venue);

        assertFalse(venue.esFechaDisponible(fecha), "Con evento activo en fecha dada no debe estar disponible.");

        e.cancelarPorAdmin();
        assertTrue(venue.esFechaDisponible(fecha), "Tras cancelar el evento, la fecha debe quedar disponible.");
    }

    @Test
    void testPuedeReagendarEvitaChoques() {
        Venue venue = new Venue("Arena", "Bogotá", 100);
        venue.aprobar();
        Organizador org = nuevoOrganizador();

        Date f1 = diaRelativo(3);
        Date f2 = diaRelativo(4);
        Date f3 = diaRelativo(10);

        Evento e1 = new Evento("E1", f1, "cultural", 5, org, venue);
        new Evento("E2", f2, "cultural", 5, org, venue);

        assertFalse(venue.puedeReagendar(e1, f2), "No se debe poder reagendar a un día ya ocupado por otro evento.");
        assertTrue(venue.puedeReagendar(e1, f3), "Se debe poder reagendar a un día libre.");
    }
}
