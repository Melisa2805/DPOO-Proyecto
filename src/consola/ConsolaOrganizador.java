package consola;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Scanner;

import eventos.Evento;
import eventos.Localidad;
import eventos.Venue;
import persistencia.PersistenciaArchivo;
import sistema.Plataforma;
import usuarios.Organizador;
import usuarios.Usuario;

public class ConsolaOrganizador {

    private static final String CARPETA_DATOS = "data/plataforma";

    private Plataforma plataforma;
    private Organizador organizadorActual;
    private final Scanner scanner;

    public static void main(String[] args) {
        ConsolaOrganizador app = new ConsolaOrganizador();
        app.ejecutar();
    }

    public ConsolaOrganizador() {
        this.scanner = new Scanner(System.in);
        this.plataforma = cargarPlataforma();
    }

    private Plataforma cargarPlataforma() {
        Plataforma p = PersistenciaArchivo.cargar(CARPETA_DATOS);
        if (p == null) {
            p = new Plataforma();
        }
        return p;
    }

    private boolean guardarPlataforma() {
        return PersistenciaArchivo.guardar(this.plataforma, CARPETA_DATOS);
    }

    private void ejecutar() {
        System.out.println("=== Boletamaster - Consola Organizador ===");
        if (!autenticarOrganizador()) {
            System.out.println("No fue posible autenticarse. Saliendo...");
            return;
        }
        if (!this.organizadorActual.isAprobado()) {
            System.out.println("Su usuario aún no ha sido aprobado por el administrador. No puede gestionar eventos.");
            return;
        }

        boolean continuar = true;
        while (continuar) {
            mostrarMenuPrincipal();
            int op = leerEntero("Seleccione una opción: ");
            switch (op) {
                case 1:
                    verMisEventos();
                    break;
                case 2:
                    crearEvento();
                    break;
                case 3:
                    gestionarLocalidades();
                    break;
                case 4:
                    sugerirVenue();
                    break;
                case 0:
                    continuar = false;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }

        if (guardarPlataforma()) {
            System.out.println("Cambios guardados correctamente. Adiós.");
        } else {
            System.out.println("No fue posible guardar los cambios. Adiós.");
        }
    }

    // --------------------------------------------
    // Autenticación
    // --------------------------------------------

    private boolean autenticarOrganizador() {
        System.out.println("\n--- Autenticación de Organizador ---");
        System.out.println("1) Iniciar sesión");
        System.out.println("2) Registrarse como nuevo organizador");
        int opcion = leerEntero("Seleccione: ");

        if (opcion == 2) {
            registrarNuevoOrganizador();
        }

        for (int i = 0; i < 3; i = i + 1) {
            String login = leerTextoObligatorio("Login: ");
            String password = leerTextoObligatorio("Password: ");
            Usuario u = plataforma.buscarUsuarioPorLogin(login);
            if (u instanceof Organizador) {
                if (u.autenticar(password)) {
                    this.organizadorActual = (Organizador) u;
                    System.out.println("Autenticación exitosa. Bienvenido, " + u.getNombre());
                    return true;
                }
            }
            System.out.println("Credenciales inválidas.");
        }
        return false;
    }

    private void registrarNuevoOrganizador() {
        System.out.println("\n--- Registro de nuevo organizador ---");
        String login = leerTextoObligatorio("Nuevo login: ");
        String password = leerTextoObligatorio("Password: ");
        String nombre = leerTexto("Nombre (opcional): ");
        try {
            Organizador org = new Organizador(login, password, nombre);
            boolean ok = this.plataforma.registrarOrganizador(org);
            if (ok) {
                System.out.println("Organizador registrado con éxito.");
                System.out.println("Debe esperar aprobación del administrador antes de crear eventos.");
                guardarPlataforma();
            } else {
                System.out.println("No se pudo registrar el organizador (login duplicado u otro problema).");
            }
        } catch (IllegalArgumentException ex) {
            System.out.println("Error al registrar organizador: " + ex.getMessage());
        }
    }

    // --------------------------------------------
    // Menú y helpers
    // --------------------------------------------

    private void mostrarMenuPrincipal() {
        System.out.println("\n--- Menú Organizador ---");
        System.out.println("1) Ver mis eventos");
        System.out.println("2) Crear nuevo evento");
        System.out.println("3) Gestionar localidades de un evento");
        System.out.println("4) Sugerir nuevo venue");
        System.out.println("0) Salir");
    }

    private int leerEntero(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String linea = scanner.nextLine();
            if (linea == null) {
                System.out.println("Entrada inválida, intente de nuevo.");
                continue;
            }
            try {
                return Integer.parseInt(linea.trim());
            } catch (NumberFormatException ex) {
                System.out.println("Ingrese un número entero válido.");
            }
        }
    }

    private double leerDouble(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String linea = scanner.nextLine();
            if (linea == null) {
                System.out.println("Entrada inválida, intente de nuevo.");
                continue;
            }
            try {
                return Double.parseDouble(linea.trim());
            } catch (NumberFormatException ex) {
                System.out.println("Ingrese un número válido (puede tener decimales).");
            }
        }
    }

    private String leerTexto(String mensaje) {
        System.out.print(mensaje);
        String linea = scanner.nextLine();
        if (linea == null) {
            return "";
        }
        return linea;
    }

    private String leerTextoObligatorio(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String linea = scanner.nextLine();
            if (linea != null) {
                linea = linea.trim();
            }
            if (linea != null && !linea.isEmpty()) {
                return linea;
            }
            System.out.println("El valor no puede ser vacío.");
        }
    }

    private Date leerFechaBasica() {
        System.out.println("Ingrese la fecha del evento:");
        int anio = leerEntero("Año (YYYY): ");
        int mes = leerEntero("Mes (1-12): ");
        int dia = leerEntero("Día (1-31): ");
        Calendar cal = Calendar.getInstance();
        cal.setLenient(false);
        try {
            cal.set(anio, mes - 1, dia, 20, 0, 0); // hora 20:00 por defecto
            return cal.getTime();
        } catch (IllegalArgumentException e) {
            System.out.println("Fecha inválida. Se usará la fecha actual.");
            return new Date();
        }
    }

    // --------------------------------------------
    // Funcionalidades
    // --------------------------------------------

    private void verMisEventos() {
        System.out.println("\n--- Mis eventos ---");
        ArrayList<Evento> eventosOrg = organizadorActual.getEventos();
        if (eventosOrg.isEmpty()) {
            System.out.println("No tiene eventos registrados.");
            return;
        }
        Date ahora = new Date();
        for (int i = 0; i < eventosOrg.size(); i = i + 1) {
            Evento e = eventosOrg.get(i);
            String estado;
            if (e.estaCancelado()) {
                estado = "CANCELADO";
            } else if (e.estaExpirado(ahora)) {
                estado = "FINALIZADO";
            } else {
                estado = "VIGENTE";
            }
            System.out.println((i + 1) + ") " + e.getNombre()
                    + " | Fecha: " + e.getFecha()
                    + " | Venue: " + (e.getVenue() == null ? "(sin venue)" : e.getVenue().getNombre())
                    + " | Estado: " + estado);
        }
    }

    private void crearEvento() {
        System.out.println("\n--- Crear nuevo evento ---");
        String nombre = leerTextoObligatorio("Nombre del evento: ");
        String tipo = leerTextoObligatorio("Tipo (musical, cultural, deportivo, religioso, etc.): ");
        int maxTiquetes = leerEntero("Máximo de tiquetes por transacción: ");
        if (maxTiquetes <= 0) {
            System.out.println("El máximo de tiquetes debe ser positivo.");
            return;
        }
        Date fecha = leerFechaBasica();

        Venue venueSeleccionado = seleccionarVenueAprobado();
        if (venueSeleccionado == null) {
            System.out.println("No se seleccionó un venue aprobado. No se puede crear el evento.");
            return;
        }

        try {
            Evento e = new Evento(nombre, fecha, tipo, maxTiquetes, organizadorActual, venueSeleccionado);
            // Registrar en plataforma (también valida organizador aprobado y venue
            // aprobado)
            boolean ok = plataforma.registrarEvento(e);
            if (ok) {
                organizadorActual.registrarEventoPropio(e);
                System.out.println("Evento creado y registrado en la plataforma.");
                guardarPlataforma();
            } else {
                System.out.println("No se pudo registrar el evento en la plataforma (verifique aprobación/venue).");
            }
        } catch (IllegalArgumentException ex) {
            System.out.println("Error al crear el evento: " + ex.getMessage());
        }
    }

    private Venue seleccionarVenueAprobado() {
        System.out.println("\n--- Seleccionar venue aprobado ---");
        ArrayList<Venue> todos = plataforma.getVenues();
        ArrayList<Venue> aprobados = new ArrayList<Venue>();
        for (int i = 0; i < todos.size(); i = i + 1) {
            Venue v = todos.get(i);
            if (v.isAprobado()) {
                aprobados.add(v);
            }
        }
        if (aprobados.isEmpty()) {
            System.out.println("No hay venues aprobados disponibles.");
            return null;
        }
        for (int i = 0; i < aprobados.size(); i = i + 1) {
            Venue v = aprobados.get(i);
            System.out.println((i + 1) + ") " + v.getNombre()
                    + " | Ubicación: " + v.getUbicacion()
                    + " | Capacidad: " + v.getCapacidadMaxima());
        }
        int idx = leerEntero("Seleccione un venue: ");
        if (idx < 1 || idx > aprobados.size()) {
            System.out.println("Selección inválida.");
            return null;
        }
        return aprobados.get(idx - 1);
    }

    private void gestionarLocalidades() {
        System.out.println("\n--- Gestionar localidades de un evento ---");
        ArrayList<Evento> eventosOrg = organizadorActual.getEventos();
        if (eventosOrg.isEmpty()) {
            System.out.println("No tiene eventos registrados.");
            return;
        }
        for (int i = 0; i < eventosOrg.size(); i = i + 1) {
            Evento e = eventosOrg.get(i);
            System.out.println((i + 1) + ") " + e.getNombre() + " | Fecha: " + e.getFecha());
        }
        int idx = leerEntero("Seleccione evento: ");
        if (idx < 1 || idx > eventosOrg.size()) {
            System.out.println("Selección inválida.");
            return;
        }
        Evento seleccionado = eventosOrg.get(idx - 1);
        boolean seguir = true;
        while (seguir) {
            System.out.println("\n--- Localidades de " + seleccionado.getNombre() + " ---");
            ArrayList<Localidad> locs = seleccionado.getLocalidades();
            if (locs.isEmpty()) {
                System.out.println("(Sin localidades definidas)");
            } else {
                for (int i = 0; i < locs.size(); i = i + 1) {
                    Localidad l = locs.get(i);
                    System.out.println((i + 1) + ") " + l.getNombre()
                            + " | Capacidad: " + l.getCapacidad()
                            + " | Precio base: " + l.getPrecioBase()
                            + " | Numerada: " + (l.esNumerada() ? "sí" : "no"));
                }
            }
            System.out.println("1) Agregar localidad");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");
            if (op == 1) {
                agregarLocalidadAEvento(seleccionado);
            } else if (op == 0) {
                seguir = false;
            } else {
                System.out.println("Opción inválida.");
            }
        }
    }

    private void agregarLocalidadAEvento(Evento evento) {
        System.out.println("\n--- Agregar localidad a " + evento.getNombre() + " ---");
        String nombre = leerTextoObligatorio("Nombre de la localidad: ");
        int capacidad = leerEntero("Capacidad: ");
        if (capacidad < 0) {
            System.out.println("La capacidad no puede ser negativa.");
            return;
        }
        double precioBase = leerDouble("Precio base: ");
        if (precioBase < 0.0) {
            System.out.println("El precio base no puede ser negativo.");
            return;
        }
        System.out.println("¿Es numerada? (1 = Sí, 2 = No)");
        int opNum = leerEntero("Opción: ");
        boolean numerada = (opNum == 1);
        try {
            Localidad nueva = new Localidad(nombre, capacidad, precioBase, numerada);
            boolean ok = evento.agregarLocalidad(nueva);
            if (ok) {
                System.out.println("Localidad agregada.");
                guardarPlataforma();
            } else {
                System.out.println("No se pudo agregar la localidad (nombre duplicado o supera capacidad del venue).");
            }
        } catch (IllegalArgumentException ex) {
            System.out.println("Error al crear localidad: " + ex.getMessage());
        }
    }

    private void sugerirVenue() {
        System.out.println("\n--- Sugerir nuevo venue ---");
        String nombre = leerTextoObligatorio("Nombre del venue: ");
        String ubicacion = leerTexto("Ubicación (ciudad, zona, etc.): ");
        int capacidad = leerEntero("Capacidad máxima: ");
        if (capacidad <= 0) {
            System.out.println("La capacidad máxima debe ser positiva.");
            return;
        }
        try {
            Venue v = new Venue(nombre, ubicacion, capacidad);
            boolean ok = organizadorActual.sugerirVenue(v);
            if (ok) {
                boolean reg = plataforma.registrarVenue(v);
                if (reg) {
                    System.out.println("Venue sugerido y registrado. El administrador debe aprobarlo.");
                    guardarPlataforma();
                } else {
                    System.out.println("Venue sugerido, pero no se pudo registrar en la plataforma.");
                }
            } else {
                System.out.println("No se pudo registrar la sugerencia de venue.");
            }
        } catch (IllegalArgumentException ex) {
            System.out.println("Error al crear venue: " + ex.getMessage());
        }
    }
}
