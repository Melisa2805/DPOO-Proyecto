package usuarios;

import java.io.Serializable;

public abstract class Cliente extends Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    private double saldoVirtual;

    protected Cliente(String login, String password, String nombre) {
        super(login, password, nombre);
        this.saldoVirtual = 0.0;
    }

    public void depositarSaldo(double monto) {
        if (monto < 0.0) {
            throw new IllegalArgumentException("El depósito no puede ser negativo.");
        }
        this.saldoVirtual = this.saldoVirtual + monto;
    }

    public boolean debitarSaldo(double monto) {
        if (monto < 0.0) {
            return false;
        }
        if (this.saldoVirtual < monto) {
            return false;
        }
        this.saldoVirtual = this.saldoVirtual - monto;
        return true;
    }

    public boolean transferirSaldoA(Cliente destino, double monto) {
        if (destino == null) {
            return false;
        }
        if (debitarSaldo(monto)) {
            destino.depositarSaldo(monto);
            return true;
        }
        return false;
    }

    public double getSaldoVirtual() {
        return this.saldoVirtual;
    }
}
