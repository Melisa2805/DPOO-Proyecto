package tests;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import transacciones.Reembolso;
import usuarios.Administrador;
import usuarios.Comprador;

public class ReembolsoTest {

    @Test
    void testFlujoAprobacionYAcreditacion() {
        String loginCli = "cli-reemb-" + System.nanoTime();
        Comprador cli = new Comprador(loginCli, "pwd", "Cliente");
        Administrador admin = new Administrador("admin-reemb-" + System.nanoTime(), "pwd", "Admin");

        Reembolso r = new Reembolso(cli.getLogin(), 123, 5000.0, "CALAMIDAD");
        assertEquals(Reembolso.ESTADO_SOLICITADO, r.getEstadoReembolso());

        assertTrue(r.aprobar(4000.0), "Debe poder aprobar un reembolso solicitado con monto > 0.");
        assertEquals(Reembolso.ESTADO_APROBADO, r.getEstadoReembolso());
        assertTrue(r.getMontoAprobado() > 0.0);
        assertNotNull(r.getFechaDecision());

        assertTrue(r.acreditar(admin, cli), "Debe poder acreditarse un reembolso aprobado.");
        assertEquals(Reembolso.ESTADO_ACREDITADO, r.getEstadoReembolso());
        assertNotNull(r.getFechaAcreditacion());
        assertEquals(4000.0, cli.getSaldoVirtual(), 0.0001);
    }

    @Test
    void testRechazoImpideAcreditar() {
        String loginCli = "cli-reemb2-" + System.nanoTime();
        Comprador cli = new Comprador(loginCli, "pwd", "Cliente");
        Administrador admin = new Administrador("admin-reemb2-" + System.nanoTime(), "pwd", "Admin");

        Reembolso r = new Reembolso(cli.getLogin(), 1, 3000.0, "OTRO");
        assertTrue(r.rechazar("No procede"));
        assertEquals(Reembolso.ESTADO_RECHAZADO, r.getEstadoReembolso());

        assertFalse(r.acreditar(admin, cli), "No debe acreditarse un reembolso rechazado.");
        assertEquals(0.0, cli.getSaldoVirtual(), 0.0001);
    }
}
