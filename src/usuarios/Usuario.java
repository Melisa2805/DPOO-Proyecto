package usuarios;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Random;

public abstract class Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Random RNG = new Random();
    private static final HashSet<Integer> IDS_USADOS = new HashSet<Integer>();
    private static final HashSet<String> LOGINS_USADOS = new HashSet<String>();

    private final int id;
    private final String login;
    private String password;
    private String nombre;

    protected Usuario(String login, String password, String nombre) {
        if (login == null || login.trim().isEmpty()) {
            throw new IllegalArgumentException("El login no puede ser vacío.");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("El password no puede ser vacío.");
        }
        if (LOGINS_USADOS.contains(login)) {
            throw new IllegalArgumentException("El login ya está en uso: " + login);
        }
        this.id = generarIdUnico();
        this.login = login;
        this.password = password;
        this.nombre = nombre != null ? nombre : "";
        LOGINS_USADOS.add(login);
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
            throw new IllegalStateException("No fue posible generar un id único para el usuario.");
        }
        return id;
    }

    public boolean autenticar(String passwordIngresada) {
        if (passwordIngresada == null) {
            return false;
        }
        return this.password.equals(passwordIngresada);
    }

    public boolean cambiarPassword(String passwordActual, String passwordNueva) {
        if (!autenticar(passwordActual)) {
            return false;
        }
        if (passwordNueva == null || passwordNueva.trim().isEmpty()) {
            return false;
        }
        this.password = passwordNueva;
        return true;
    }

    public int getId() {
        return this.id;
    }

    public String getLogin() {
        return this.login;
    }

    public String getNombre() {
        return this.nombre;
    }

    public void setNombre(String nuevoNombre) {
        if (nuevoNombre == null) {
            return;
        }
        this.nombre = nuevoNombre;
    }

    @Override
    public String toString() {
        return "Usuario{id=" + id + ", login=" + login + ", nombre=" + nombre + "}";
    }
}
