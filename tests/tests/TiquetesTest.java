package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import tiquetes.Tiquete;
import tiquetes.TiqueteBasico;
import tiquetes.TiqueteDeluxe;
import tiquetes.TiqueteMultiple;
import usuarios.Organizador;

public class TiquetesTest {

    private Date diaRelativo(int dias) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.DAY_OF_YEAR, dias);
        return c.getTime();
    }

    private Organizador nuevoOrganizador() {
        String login = "org-tiq-" + System.nanoTime();
        return new Organizador(login, "pwd", "Org Tiq " + login);
    }

    @BeforeEach
    void resetCostoEmision() {
        Tiquete.setCostoEmisionFijo(0.0);
    }

    @Test
    void testRecalcularPrecioFinalTiqueteBasico() {
        Venue v = new Venue("Estadio", "Bogotá", 100);
        v.aprobar();
        Organizador org = nuevoOrganizador();
        Date fecha = diaRelativo(5);
        Evento e = new Evento("Concierto", fecha, "musical", 5, org, v);
        Localidad loc = new Localidad("General", 100, 10000.0, false);

        assertTrue(e.agregarLocalidad(loc));

        Tiquete.setCostoEmisionFijo(1000.0);

        TiqueteBasico t = new TiqueteBasico(fecha, "cli", e, loc);
        t.setPorcentajeServicio(0.2);
        t.recalcularPrecioFinal();

        // base 10000, servicio 20% = 2000, emision 1000 -> 13000
        assertEquals(13000.0, t.getPrecio(), 0.0001);
    }

    @Test
    void testRecalcularPrecioFinalTiqueteMultiple() {
        Date fecha = diaRelativo(2);
        Tiquete.setCostoEmisionFijo(1000.0);

        TiqueteMultiple pack = new TiqueteMultiple(fecha, "cli", 50000.0);
        pack.setPorcentajeServicio(0.1);
        pack.recalcularPrecioFinal();

        // base 50000, servicio 10% = 5000, emision 1000 -> 56000
        assertEquals(56000.0, pack.getPrecio(), 0.0001);
    }

    @Test
    void testTransferirBasicoValidaAutenticacionYFecha() {
        Venue v = new Venue("Teatro", "Bogotá", 100);
        v.aprobar();
        Organizador org = nuevoOrganizador();

        Date futura = diaRelativo(3);
        Evento eFuturo = new Evento("Futuro", futura, "cultural", 5, org, v);
        Localidad loc = new Localidad("Platea", 50, 20000.0, false);
        assertTrue(eFuturo.agregarLocalidad(loc));

        TiqueteBasico t = new TiqueteBasico(futura, "cli", eFuturo, loc);

        assertFalse(t.transferirA(null, true), "No debe transferir a login nulo.");
        assertFalse(t.transferirA("nuevo", false), "No debe transferir si no está autenticado.");
        assertTrue(t.transferirA("nuevo", true), "Debe transferir con login válido y autenticación.");
        assertEquals("nuevo", t.getTitularLogin());

        Date pasada = diaRelativo(-5);
        Evento ePasado = new Evento("Viejo", pasada, "cultural", 5, org, v);
        Localidad loc2 = new Localidad("Galería", 50, 15000.0, false);
        assertTrue(ePasado.agregarLocalidad(loc2));
        TiqueteBasico tPasado = new TiqueteBasico(pasada, "x", ePasado, loc2);

        assertFalse(tPasado.transferirA("alguien", true), "No debe transferir un tiquete vencido.");
    }

    @Test
    void testTransferirTodoPaquete() {
        Venue v = new Venue("Coliseo", "Bogotá", 100);
        v.aprobar();
        Organizador org = nuevoOrganizador();
        Date fecha = diaRelativo(4);
        Evento e = new Evento("Evento", fecha, "deportivo", 5, org, v);
        Localidad loc = new Localidad("Lateral", 50, 30000.0, false);
        assertTrue(e.agregarLocalidad(loc));

        TiqueteMultiple pack = new TiqueteMultiple(fecha, "cli", 60000.0);
        TiqueteBasico t1 = new TiqueteBasico(fecha, "cli", e, loc);
        TiqueteBasico t2 = new TiqueteBasico(fecha, "cli", e, loc);
        pack.agregarTiquete(t1);
        pack.agregarTiquete(t2);

        assertTrue(pack.transferirTodoPaquete("nuevo", true), "Debe poder transferir todo el paquete.");
        assertEquals("nuevo", pack.getTitularLogin());
        assertEquals("nuevo", t1.getTitularLogin());
        assertEquals("nuevo", t2.getTitularLogin());
    }

    @Test
    void testTiqueteDeluxeYItemsNoSonTransferibles() {
        Date fecha = diaRelativo(2);
        TiqueteDeluxe deluxe = new TiqueteDeluxe(fecha, "cli", 80000.0);

        // Construimos un evento y localidad sólo para crear los básicos
        Venue v = new Venue("VIPVenue", "Bogotá", 10);
        v.aprobar();
        Organizador org = nuevoOrganizador();
        Evento e = new Evento("Gala", fecha, "musical", 5, org, v);
        Localidad vip = new Localidad("VIP", 10, 100000.0, false);
        assertTrue(e.agregarLocalidad(vip));

        TiqueteBasico t1 = new TiqueteBasico(fecha, "cli", e, vip);
        TiqueteBasico t2 = new TiqueteBasico(fecha, "cli", e, vip);
        deluxe.agregarTiquete(t1);
        deluxe.agregarTiquete(t2);

        assertFalse(deluxe.esTransferible(), "Un paquete Deluxe no debe ser transferible.");
        assertFalse(deluxe.transferirTodoPaquete("nuevo", true));
        assertFalse(deluxe.transferirA("nuevo", true));

        // Los items marcados con paquete Deluxe tampoco deben ser transferibles
        assertFalse(t1.esTransferible(), "Los tiquetes dentro de un Deluxe no son transferibles.");
        assertFalse(t1.transferirA("otro", true));
    }
}
