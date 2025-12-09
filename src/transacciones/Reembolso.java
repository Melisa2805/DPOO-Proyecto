package transacciones;

import java.io.Serializable;
import java.util.Date;

import usuarios.Administrador;
import usuarios.Cliente;

public class Reembolso extends Transaccion implements Serializable {

    private static final long serialVersionUID = 1L;

    // ---- Estados de reembolso ----
    public static final String ESTADO_SOLICITADO = "SOLICITADO";
    public static final String ESTADO_APROBADO = "APROBADO";
    public static final String ESTADO_RECHAZADO = "RECHAZADO";
    public static final String ESTADO_ACREDITADO = "ACREDITADO";

    // ---- Referencia y datos ----
    private final int idTransaccionOriginal; // transacción origen (compra)
    private String motivo;                   // "CANCELACION_ADMIN", "INSOLVENCIA", "CALAMIDAD", etc.

    private String estadoReembolso;
    private final Date fechaSolicitud;
    private Date fechaDecision;
    private Date fechaAcreditacion;

    private double montoSolicitado;
    private double montoAprobado;

    public Reembolso(String solicitanteLogin, int idTransaccionOriginal, double montoSolicitado, String motivo) {
        super(solicitanteLogin);
        if (idTransaccionOriginal < 0) {
            throw new IllegalArgumentException("El id de la transacción original no es válido.");
        }
        if (montoSolicitado <= 0.0) {
            throw new IllegalArgumentException("El monto solicitado debe ser positivo.");
        }
        this.idTransaccionOriginal = idTransaccionOriginal;
        this.motivo = motivo != null ? motivo : "";
        this.estadoReembolso = ESTADO_SOLICITADO;
        this.fechaSolicitud = new Date();
        this.fechaDecision = null;
        this.fechaAcreditacion = null;
        this.montoSolicitado = montoSolicitado;
        this.montoAprobado = 0.0;
    }

    // ---- Flujo de reembolso ----
    public boolean aprobar(double montoAprobado) {
        if (!ESTADO_SOLICITADO.equals(this.estadoReembolso)) {
            return false;
        }
        if (montoAprobado <= 0.0) {
            return false;
        }
        this.montoAprobado = montoAprobado;
        this.estadoReembolso = ESTADO_APROBADO;
        this.fechaDecision = new Date();
        return true;
    }

    public boolean rechazar(String razon) {
        if (!ESTADO_SOLICITADO.equals(this.estadoReembolso)) {
            return false;
        }
        if (razon != null && !razon.trim().isEmpty()) {
            this.motivo = razon;
        }
        this.estadoReembolso = ESTADO_RECHAZADO;
        this.fechaDecision = new Date();
        return true;
    }

    public boolean acreditar(Administrador admin, Cliente cliente) {
        if (!ESTADO_APROBADO.equals(this.estadoReembolso)) {
            return false;
        }
        if (admin == null || cliente == null) {
            return false;
        }
        boolean ok = admin.acreditarReembolso(cliente, this.montoAprobado, this.motivo);
        if (ok) {
            this.estadoReembolso = ESTADO_ACREDITADO;
            this.fechaAcreditacion = new Date();
            return true;
        }
        return false;
    }

    // ---- Getters/Setters ----
    public int getIdTransaccionOriginal() {
        return this.idTransaccionOriginal;
    }

    public String getMotivo() {
        return this.motivo;
    }

    public void setMotivo(String nuevoMotivo) {
        if (nuevoMotivo != null) {
            this.motivo = nuevoMotivo;
        }
    }

    public String getEstadoReembolso() {
        return this.estadoReembolso;
    }

    public Date getFechaSolicitud() {
        return new Date(this.fechaSolicitud.getTime());
    }

    public Date getFechaDecision() {
        if (this.fechaDecision == null) {
            return null;
        }
        return new Date(this.fechaDecision.getTime());
    }

    public Date getFechaAcreditacion() {
        if (this.fechaAcreditacion == null) {
            return null;
        }
        return new Date(this.fechaAcreditacion.getTime());
    }

    public double getMontoSolicitado() {
        return this.montoSolicitado;
    }

    public void setMontoSolicitado(double nuevoMonto) {
        if (ESTADO_SOLICITADO.equals(this.estadoReembolso) && nuevoMonto > 0.0) {
            this.montoSolicitado = nuevoMonto;
        }
    }

    public double getMontoAprobado() {
        return this.montoAprobado;
    }

    @Override
    public String toString() {
        return "Reembolso{orig=" + idTransaccionOriginal + ", estado=" + estadoReembolso + ", aprobado=" + montoAprobado + "}";
    }
}
