package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tiquetes.Tiquete;
import tiquetes.TiqueteMultiple;
import transacciones.Transaccion;

public class TransaccionTest {

    @BeforeEach
    void resetEmision() {
        Tiquete.setCostoEmisionFijo(0.0);
    }

    @Test
    void testAgregarYQuitarTiquetesRespetaMaximo() {
        Transaccion tx = new Transaccion("cli", 2);

        TiqueteMultiple t1 = new TiqueteMultiple(new Date(), "cli", 10000.0);
        TiqueteMultiple t2 = new TiqueteMultiple(new Date(), "cli", 12000.0);
        TiqueteMultiple t3 = new TiqueteMultiple(new Date(), "cli", 14000.0);

        assertTrue(tx.agregarTiquete(t1));
        assertTrue(tx.agregarTiquete(t2));
        assertFalse(tx.agregarTiquete(t3), "No debe permitir superar maxTiquetesPorTransaccion.");

        assertTrue(tx.quitarTiquetePorId(t1.getIdUnico()), "Debe poder quitar un tiquete por id.");
        assertFalse(tx.quitarTiquetePorId(t1.getIdUnico()), "No puede quitar dos veces el mismo.");
    }

    @Test
    void testCalculosDeTotalesYDescomposicion() {
        Tiquete.setCostoEmisionFijo(1000.0);
        Transaccion tx = new Transaccion("cli", 10);

        TiqueteMultiple t1 = new TiqueteMultiple(new Date(), "cli", 10000.0);
        t1.setPorcentajeServicio(0.1);
        TiqueteMultiple t2 = new TiqueteMultiple(new Date(), "cli", 10000.0);
        t2.setPorcentajeServicio(0.1);

        assertTrue(tx.agregarTiquete(t1));
        assertTrue(tx.agregarTiquete(t2));

        double total = tx.calcularTotal(); // cada uno: 10000 + 1000 + 1000 = 12000
        assertEquals(24000.0, total, 0.0001);

        double subtotal = tx.calcularSubtotalBaseAproximado();
        assertEquals(20000.0, subtotal, 0.0001, "La base aproximada debe sumar 20000.");

        double emision = tx.calcularTotalEmision();
        assertEquals(2000.0, emision, 0.0001);

        double servicio = tx.calcularTotalRecargoServicioAproximado();
        assertEquals(2000.0, servicio, 0.0001);
    }

    @Test
    void testFinalizarPagoCambiaEstadoYNoPermiteMasCambios() {
        Tiquete.setCostoEmisionFijo(0.0);
        Transaccion tx = new Transaccion("cli", 5);

        TiqueteMultiple t = new TiqueteMultiple(new Date(), "cli", 5000.0);
        assertTrue(tx.agregarTiquete(t));

        double esperado = tx.calcularTotal();
        assertTrue(tx.finalizarPago("SALDO"));

        assertEquals(Transaccion.ESTADO_PAGADA, tx.getEstado());
        assertEquals("SALDO", tx.getMetodoPago());
        assertEquals(esperado, tx.getTotalPagado(), 0.0001);
        assertNotNull(tx.getFechaPago());

        // Ya no debe permitir agregar ni finalizar de nuevo
        assertFalse(tx.agregarTiquete(new TiqueteMultiple(new Date(), "cli", 1000.0)));
        assertFalse(tx.finalizarPago("OTRO"));
    }
}
