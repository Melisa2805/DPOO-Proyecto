package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Calendar;
import java.util.Date;

import org.junit.jupiter.api.Test;

import eventos.Localidad;

public class LocalidadTest {

    private Date hoy() {
        return new Date();
    }

    private Date diaRelativo(int dias) {
        Calendar c = Calendar.getInstance();
        c.setTime(hoy());
        c.add(Calendar.DAY_OF_YEAR, dias);
        return c.getTime();
    }

    @Test
    void testPrecioSinOfertaEsBase() {
        Localidad loc = new Localidad("General", 100, 10000.0, false);
        double precio = loc.precioVigente(hoy());
        assertEquals(10000.0, precio, 0.0001, "Sin oferta el precio debe ser el base.");
    }

    @Test
    void testPrecioConOfertaActivaAplicaDescuento() {
        Localidad loc = new Localidad("VIP", 50, 20000.0, false);
        Date desde = diaRelativo(-1);
        Date hasta = diaRelativo(1);

        boolean ok = loc.activarOferta(0.25, desde, hasta);
        assertTrue(ok, "La oferta válida debe activarse.");

        double precio = loc.precioVigente(hoy());
        assertEquals(15000.0, precio, 0.0001, "Debe aplicar descuento del 25% sobre 20000.");
    }

    @Test
    void testPrecioOfertaFueraDeVentanaNoAplica() {
        Localidad loc = new Localidad("Platea", 80, 15000.0, false);
        Date desde = diaRelativo(-10);
        Date hasta = diaRelativo(-5);

        boolean ok = loc.activarOferta(0.5, desde, hasta);
        assertTrue(ok);

        double precio = loc.precioVigente(hoy());
        assertEquals(15000.0, precio, 0.0001, "Fuera de ventana, no debe aplicarse la oferta.");
    }

    @Test
    void testReservarYLiberarAsientoNumerada() {
        Localidad loc = new Localidad("Palcos", 5, 50000.0, true);

        assertTrue(loc.reservarAsiento(1), "Debe poder reservar un asiento válido.");
        assertTrue(loc.estaAsientoOcupado(1), "El asiento debe quedar marcado como ocupado.");
        assertFalse(loc.reservarAsiento(1), "No debe poder reservar un asiento ya ocupado.");

        assertTrue(loc.liberarAsiento(1), "Debe poder liberar un asiento ocupado.");
        assertFalse(loc.estaAsientoOcupado(1), "El asiento liberado ya no debe estar ocupado.");
    }

    @Test
    void testReservarAsientoEnNoNumeradaFalla() {
        Localidad loc = new Localidad("General", 100, 30000.0, false);
        assertFalse(loc.reservarAsiento(1), "En una localidad no numerada no se deben reservar asientos.");
    }
}
