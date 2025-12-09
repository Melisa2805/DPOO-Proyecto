package transacciones;

import java.io.Serializable;
import java.util.Date;
import java.util.HashSet;
import java.util.Random;
import java.util.ArrayList;

import tiquetes.Tiquete;

public class Transaccion implements Serializable {

    private static final long serialVersionUID = 1L;

    // ---- Estados y configuración ----
    public static final String ESTADO_CREADA = "CREADA";
    public static final String ESTADO_PAGADA = "PAGADA";
    public static final String ESTADO_CANCELADA = "CANCELADA";

    private static final Random RNG = new Random();
    private static final HashSet<Integer> IDS_USADOS = new HashSet<Integer>();

    // ---- Identidad y metadatos ----
    private final int id;
    private final Date fechaCreacion;
    private Date fechaPago;

    // ---- Participación ----
    private final String compradorLogin;

    // ---- Contenido ----
    private final ArrayList<Tiquete> tiquetes;

    // ---- Control de negocio ----
    private String estado;
    private int maxTiquetesPorTransaccion;
    private String metodoPago; // "SALDO", "PASARELA"
    private double totalPagado;

    public Transaccion(String compradorLogin, int maxTiquetesPorTransaccion) {
        if (compradorLogin == null || compradorLogin.trim().isEmpty()) {
            throw new IllegalArgumentException("El login del comprador no puede ser vacío.");
        }
        if (maxTiquetesPorTransaccion <= 0) {
            throw new IllegalArgumentException("El máximo de tiquetes por transacción debe ser positivo.");
        }
        this.id = generarIdUnico();
        this.fechaCreacion = new Date();
        this.fechaPago = null;
        this.compradorLogin = compradorLogin;
        this.tiquetes = new ArrayList<Tiquete>();
        this.estado = ESTADO_CREADA;
        this.maxTiquetesPorTransaccion = maxTiquetesPorTransaccion;
        this.metodoPago = "";
        this.totalPagado = 0.0;
    }

    public Transaccion(String compradorLogin) {
        this(compradorLogin, 10);
    }

    private static int generarIdUnico() {
        int id = -1;
        int intentos = 0;
        int maxIntentos = 1_000_000;
        while (intentos < maxIntentos) {
            int candidato = RNG.nextInt(1_000_000);
            if (!IDS_USADOS.contains(candidato)) {
                IDS_USADOS.add(candidato);
                id = candidato;
                break;
            }
            intentos = intentos + 1;
        }
        if (id == -1) {
            throw new IllegalStateException("No fue posible generar un id único para la transacción.");
        }
        return id;
    }

    // ---- Gestión de tiquetes ----
    public boolean agregarTiquete(Tiquete t) {
        if (!ESTADO_CREADA.equals(this.estado)) {
            return false;
        }
        if (t == null) {
            return false;
        }
        if (this.tiquetes.size() >= this.maxTiquetesPorTransaccion) {
            return false;
        }
        t.recalcularPrecioFinal();
        this.tiquetes.add(t);
        return true;
    }

    public boolean quitarTiquetePorId(int idTiquete) {
        if (!ESTADO_CREADA.equals(this.estado)) {
            return false;
        }
        for (int i = 0; i < this.tiquetes.size(); i = i + 1) {
            Tiquete t = this.tiquetes.get(i);
            if (t.getIdUnico() == idTiquete) {
                this.tiquetes.remove(i);
                return true;
            }
        }
        return false;
    }

    public ArrayList<Tiquete> getTiquetes() {
        return new ArrayList<Tiquete>(this.tiquetes);
    }

    public double calcularTotal() {
        double suma = 0.0;
        for (int i = 0; i < this.tiquetes.size(); i = i + 1) {
            Tiquete t = this.tiquetes.get(i);
            double precio = t.getPrecio();
            if (precio <= 0.0) {
                t.recalcularPrecioFinal();
                precio = t.getPrecio();
            }
            suma = suma + precio;
        }
        return suma;
    }

    public double calcularSubtotalBaseAproximado() {
        double subtotal = 0.0;
        double emisionFija = Tiquete.getCostoEmisionFijo();
        for (int i = 0; i < this.tiquetes.size(); i = i + 1) {
            Tiquete t = this.tiquetes.get(i);
            double total = t.getPrecio();
            if (total <= 0.0) {
                t.recalcularPrecioFinal();
                total = t.getPrecio();
            }
            double p = t.getPorcentajeServicio();
            double base = (total - emisionFija) / (1.0 + p);
            if (base < 0.0) {
                base = 0.0;
            }
            subtotal = subtotal + base;
        }
        return subtotal;
    }

    public double calcularTotalRecargoServicioAproximado() {
        double total = calcularTotal();
        double base = calcularSubtotalBaseAproximado();
        double totalEmision = this.tiquetes.size() * Tiquete.getCostoEmisionFijo();
        double servicio = total - base - totalEmision;
        if (servicio < 0.0) {
            servicio = 0.0;
        }
        return servicio;
    }

    public double calcularTotalEmision() {
        return this.tiquetes.size() * Tiquete.getCostoEmisionFijo();
    }

    // ---- Pago y ciclo de vida ----
    public boolean finalizarPago(String metodoPago) {
        if (!ESTADO_CREADA.equals(this.estado)) {
            return false;
        }
        if (metodoPago == null || metodoPago.trim().isEmpty()) {
            return false;
        }
        this.metodoPago = metodoPago;
        this.totalPagado = calcularTotal();
        this.fechaPago = new Date();
        this.estado = ESTADO_PAGADA;
        return true;
    }

    public boolean cancelarAntesDePagar() {
        if (!ESTADO_CREADA.equals(this.estado)) {
            return false;
        }
        this.estado = ESTADO_CANCELADA;
        return true;
    }

    // ---- Getters/Setters ----
    public int getId() {
        return this.id;
    }

    public Date getFechaCreacion() {
        return new Date(this.fechaCreacion.getTime());
    }

    public Date getFechaPago() {
        if (this.fechaPago == null) {
            return null;
        }
        return new Date(this.fechaPago.getTime());
    }

    public String getCompradorLogin() {
        return this.compradorLogin;
    }

    public String getEstado() {
        return this.estado;
    }

    public int getMaxTiquetesPorTransaccion() {
        return this.maxTiquetesPorTransaccion;
    }

    public void setMaxTiquetesPorTransaccion(int nuevoMax) {
        if (nuevoMax > 0) {
            this.maxTiquetesPorTransaccion = nuevoMax;
        }
    }

    public String getMetodoPago() {
        return this.metodoPago;
    }

    public double getTotalPagado() {
        return this.totalPagado;
    }

    @Override
    public String toString() {
        return "Transaccion{id=" + id + ", login=" + compradorLogin + ", estado=" + estado + ", total=" + calcularTotal() + "}";
    }
}
