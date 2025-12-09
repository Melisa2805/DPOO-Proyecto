package consola;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Scanner;

import eventos.Evento;
import eventos.Venue;
import marketplace.OfertaReventa;
import marketplace.RegistroMarketplace;
import persistencia.PersistenciaArchivo;
import sistema.Plataforma;
import tarifas.CalculadoraAdministrador;
import usuarios.Administrador;
import usuarios.Cliente;
import usuarios.Organizador;
import usuarios.Usuario;

public class ConsolaAdministrador {

    private static final String CARPETA_DATOS = "data/plataforma";

    private Plataforma plataforma;
    private Administrador adminActual;
    private final Scanner scanner;

    public static void main(String[] args) {
        ConsolaAdministrador app = new ConsolaAdministrador();
        app.ejecutar();
    }

    public ConsolaAdministrador() {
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
        System.out.println("=== Boletamaster - Consola Administrador ===");

        if (!autenticarAdministrador()) {
            System.out.println("No fue posible autenticarse como administrador. Saliendo...");
            return;
        }

        boolean continuar = true;
        while (continuar) {
            mostrarMenuPrincipal();
            int opcion = leerEntero("Seleccione una opción: ");
            switch (opcion) {
                case 1:
                    gestionarOrganizadores();
                    break;
                case 2:
                    gestionarVenues();
                    break;
                case 3:
                    gestionarParametrosEconomicos();
                    break;
                case 4:
                    gestionarEventos();
                    break;
                case 5:
                    verEstadosFinancieros();
                    break;
                case 6:
                    administrarMarketplace();
                    break;
                case 7:
                    procesarReembolsoExcepcional();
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

    // ----------------------------------------------------
    // Autenticación
    // ----------------------------------------------------

    private boolean autenticarAdministrador() {
        // Si no hay administrador, obligamos a crear uno
        if (this.plataforma.getAdministrador() == null) {
            System.out.println("\nNo hay administrador registrado en la plataforma.");
            System.out.println("Debe crear el administrador inicial.");
            registrarNuevoAdministrador();
        }

        if (this.plataforma.getAdministrador() == null) {
            // No se logró registrar correctamente
            return false;
        }

        System.out.println("\n--- Autenticación de Administrador ---");
        for (int intentos = 0; intentos < 3; intentos = intentos + 1) {
            String login = leerTextoObligatorio("Login: ");
            String password = leerTextoObligatorio("Password: ");
            Usuario u = plataforma.buscarUsuarioPorLogin(login);
            if (u instanceof Administrador && u == plataforma.getAdministrador()) {
                if (u.autenticar(password)) {
                    this.adminActual = (Administrador) u;
                    System.out.println("Autenticación exitosa. Bienvenido, " + u.getNombre());
                    return true;
                }
            }
            System.out.println("Credenciales inválidas o el usuario no es administrador.");
        }
        return false;
    }

    private void registrarNuevoAdministrador() {
        System.out.println("\n--- Registro de administrador inicial ---");
        boolean registrado = false;

        for (int intentos = 0; intentos < 3 && !registrado; intentos = intentos + 1) {
            String login = leerTextoObligatorio("Nuevo login de administrador: ");
            String password = leerTextoObligatorio("Password: ");
            String nombre = leerTexto("Nombre: ");
            try {
                Administrador admin = new Administrador(login, password, nombre);
                boolean ok = this.plataforma.registrarAdministrador(admin);
                if (!ok) {
                    System.out.println("Ya existe un administrador registrado. No se puede registrar otro.");
                    return;
                }
                System.out.println("Administrador registrado con éxito.");
                // Persistimos inmediatamente el nuevo administrador y la sincronización
                guardarPlataforma();
                registrado = true;
            } catch (IllegalArgumentException ex) {
                System.out.println("Error al registrar administrador: " + ex.getMessage());
            }
        }

        if (!registrado) {
            System.out.println("No se pudo registrar el administrador.");
        }
    }

    // ----------------------------------------------------
    // Menú principal y helpers de lectura
    // ----------------------------------------------------

    private void mostrarMenuPrincipal() {
        System.out.println("\n--- Menú Administrador ---");
        System.out.println("1) Gestionar organizadores");
        System.out.println("2) Gestionar venues");
        System.out.println("3) Gestionar parámetros económicos");
        System.out.println("4) Gestionar eventos");
        System.out.println("5) Ver estados financieros");
        System.out.println("6) Administrar Marketplace de reventa");
        System.out.println("7) Procesar reembolso excepcional");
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

    private Date leerFecha(String mensaje) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        sdf.setLenient(false);
        while (true) {
            String texto = leerTextoObligatorio(mensaje + " (formato yyyy-MM-dd): ");
            try {
                return sdf.parse(texto.trim());
            } catch (ParseException ex) {
                System.out.println("Fecha inválida. Intente de nuevo.");
            }
        }
    }

    // ----------------------------------------------------
    // 1) Gestión de organizadores
    // ----------------------------------------------------

    private void gestionarOrganizadores() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- Gestión de organizadores ---");
            System.out.println("1) Listar todos los organizadores");
            System.out.println("2) Listar organizadores pendientes de aprobación");
            System.out.println("3) Aprobar organizador");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");

            switch (op) {
                case 1:
                    listarOrganizadores(false);
                    break;
                case 2:
                    listarOrganizadores(true);
                    break;
                case 3:
                    aprobarOrganizador();
                    break;
                case 0:
                    volver = true;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }
    }

    private void listarOrganizadores(boolean soloPendientes) {
        // USAMOS LA PLATAFORMA COMO FUENTE DE VERDAD COMPARTIDA
        ArrayList<Organizador> orgs = this.plataforma.getOrganizadores();
        if (orgs.isEmpty()) {
            System.out.println("No hay organizadores registrados.");
            return;
        }
        System.out.println("\nOrganizadores" + (soloPendientes ? " pendientes de aprobación" : "") + ":");
        for (int i = 0; i < orgs.size(); i = i + 1) {
            Organizador o = orgs.get(i);
            if (soloPendientes && o.isAprobado()) {
                continue;
            }
            System.out.println((i + 1) + ") " + o.getLogin() + " - " + o.getNombre()
                    + " - Aprobado: " + (o.isAprobado() ? "sí" : "no"));
        }
    }

    private void aprobarOrganizador() {
        // Base: todos los organizadores que existen en la plataforma
        ArrayList<Organizador> orgs = this.plataforma.getOrganizadores();
        ArrayList<Organizador> pendientes = new ArrayList<Organizador>();
        for (int i = 0; i < orgs.size(); i = i + 1) {
            if (!orgs.get(i).isAprobado()) {
                pendientes.add(orgs.get(i));
            }
        }
        if (pendientes.isEmpty()) {
            System.out.println("No hay organizadores pendientes de aprobación.");
            return;
        }

        System.out.println("\nOrganizadores pendientes:");
        for (int i = 0; i < pendientes.size(); i = i + 1) {
            Organizador o = pendientes.get(i);
            System.out.println((i + 1) + ") " + o.getLogin() + " - " + o.getNombre());
        }

        int idx = leerEntero("Seleccione el número del organizador a aprobar: ");
        if (idx < 1 || idx > pendientes.size()) {
            System.out.println("Selección inválida.");
            return;
        }
        Organizador seleccionado = pendientes.get(idx - 1);
        boolean ok = this.plataforma.aprobarOrganizador(seleccionado);
        if (ok) {
            System.out.println("Organizador " + seleccionado.getLogin() + " aprobado correctamente.");
            guardarPlataforma();
        } else {
            System.out.println("No fue posible aprobar al organizador.");
        }
    }

    // ----------------------------------------------------
    // 2) Gestión de venues
    // ----------------------------------------------------

    private void gestionarVenues() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- Gestión de venues ---");
            System.out.println("1) Listar todos los venues");
            System.out.println("2) Listar venues aprobados");
            System.out.println("3) Listar venues pendientes de aprobación");
            System.out.println("4) Crear nuevo venue");
            System.out.println("5) Aprobar venue existente");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");

            switch (op) {
                case 1:
                    listarVenues(false, false);
                    break;
                case 2:
                    listarVenues(true, false);
                    break;
                case 3:
                    listarVenues(false, true);
                    break;
                case 4:
                    crearVenue();
                    break;
                case 5:
                    aprobarVenue();
                    break;
                case 0:
                    volver = true;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }
    }

    private void listarVenues(boolean soloAprobados, boolean soloPendientes) {
        ArrayList<Venue> venues = this.plataforma.getVenues();
        if (venues.isEmpty()) {
            System.out.println("No hay venues registrados.");
            return;
        }
        System.out.println("\nListado de venues:");
        for (int i = 0; i < venues.size(); i = i + 1) {
            Venue v = venues.get(i);
            if (soloAprobados && !v.isAprobado()) {
                continue;
            }
            if (soloPendientes && v.isAprobado()) {
                continue;
            }
            System.out.println((i + 1) + ") " + v.getNombre()
                    + " - Ubicación: " + v.getUbicacion()
                    + " - Capacidad: " + v.getCapacidadMaxima()
                    + " - Aprobado: " + (v.isAprobado() ? "sí" : "no"));
        }
    }

    private void crearVenue() {
        System.out.println("\n--- Crear nuevo venue ---");
        String nombre = leerTextoObligatorio("Nombre del venue: ");
        String ubicacion = leerTexto("Ubicación: ");
        int capacidad = leerEntero("Capacidad máxima: ");
        if (capacidad <= 0) {
            System.out.println("La capacidad máxima debe ser positiva.");
            return;
        }
        try {
            Venue v = new Venue(nombre, ubicacion, capacidad);
            boolean ok = this.plataforma.registrarVenue(v);
            if (!ok) {
                System.out.println("No se pudo registrar el venue (posiblemente repetido).");
                return;
            }
            System.out.println("Venue creado. ¿Desea aprobarlo inmediatamente?");
            System.out.println("1) Sí");
            System.out.println("2) No");
            int op = leerEntero("Opción: ");
            if (op == 1) {
                boolean okA = this.plataforma.aprobarVenue(v);
                if (okA) {
                    System.out.println("Venue aprobado correctamente.");
                } else {
                    System.out.println("No se pudo aprobar el venue.");
                }
            } else {
                System.out.println("Venue creado pero no aprobado. Podrá aprobarlo más adelante.");
            }
            guardarPlataforma();
        } catch (IllegalArgumentException ex) {
            System.out.println("Error al crear venue: " + ex.getMessage());
        }
    }

    private void aprobarVenue() {
        ArrayList<Venue> venues = this.plataforma.getVenues();
        ArrayList<Venue> pendientes = new ArrayList<Venue>();
        for (int i = 0; i < venues.size(); i = i + 1) {
            if (!venues.get(i).isAprobado()) {
                pendientes.add(venues.get(i));
            }
        }
        if (pendientes.isEmpty()) {
            System.out.println("No hay venues pendientes de aprobación.");
            return;
        }

        System.out.println("\nVenues pendientes:");
        for (int i = 0; i < pendientes.size(); i = i + 1) {
            Venue v = pendientes.get(i);
            System.out.println((i + 1) + ") " + v.getNombre()
                    + " - Ubicación: " + v.getUbicacion()
                    + " - Capacidad: " + v.getCapacidadMaxima());
        }

        int idx = leerEntero("Seleccione el número del venue a aprobar: ");
        if (idx < 1 || idx > pendientes.size()) {
            System.out.println("Selección inválida.");
            return;
        }

        Venue seleccionado = pendientes.get(idx - 1);
        boolean ok = this.plataforma.aprobarVenue(seleccionado);
        if (ok) {
            System.out.println("Venue aprobado correctamente.");
            guardarPlataforma();
        } else {
            System.out.println("No se pudo aprobar el venue.");
        }
    }

    // ----------------------------------------------------
    // 3) Parámetros económicos
    // ----------------------------------------------------

    private void gestionarParametrosEconomicos() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- Parámetros económicos ---");
            System.out.println("1) Ver parámetros actuales");
            System.out.println("2) Modificar costo de emisión fijo");
            System.out.println("3) Modificar porcentaje de servicio por tipo de evento");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");

            switch (op) {
                case 1:
                    verParametrosActuales();
                    break;
                case 2:
                    modificarCostoEmision();
                    break;
                case 3:
                    modificarPorcentajesServicio();
                    break;
                case 0:
                    volver = true;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }
    }

    private void verParametrosActuales() {
        System.out.println("\n--- Parámetros actuales ---");
        System.out.println("Costo de emisión fijo: " + adminActual.getCostoEmisionFijo());
        System.out.println("Porcentaje servicio musical: " + adminActual.getPorcentajeServicioMusical());
        System.out.println("Porcentaje servicio cultural: " + adminActual.getPorcentajeServicioCultural());
        System.out.println("Porcentaje servicio deportivo: " + adminActual.getPorcentajeServicioDeportivo());
        System.out.println("Porcentaje servicio religioso: " + adminActual.getPorcentajeServicioReligioso());
        System.out.println("Nota: Los porcentajes se interpretan como proporciones (0.20 = 20%).");
    }

    private void modificarCostoEmision() {
        System.out.println("\n--- Modificar costo de emisión fijo ---");
        double valor = leerDouble("Nuevo costo de emisión (>= 0): ");
        if (valor < 0.0) {
            System.out.println("El costo de emisión no puede ser negativo.");
            return;
        }
        try {
            adminActual.setCostoEmisionFijo(valor);
            System.out.println("Costo de emisión actualizado.");
            guardarPlataforma();
        } catch (IllegalArgumentException ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    private void modificarPorcentajesServicio() {
        System.out.println("\n--- Modificar porcentajes de servicio ---");
        System.out.println("Recuerde que 0.20 significa 20%.");

        double pMus = leerDouble("Nuevo porcentaje para eventos musicales: ");
        double pCul = leerDouble("Nuevo porcentaje para eventos culturales: ");
        double pDep = leerDouble("Nuevo porcentaje para eventos deportivos: ");
        double pRel = leerDouble("Nuevo porcentaje para eventos religiosos: ");

        try {
            adminActual.setPorcentajeServicioMusical(pMus);
            adminActual.setPorcentajeServicioCultural(pCul);
            adminActual.setPorcentajeServicioDeportivo(pDep);
            adminActual.setPorcentajeServicioReligioso(pRel);
            System.out.println("Porcentajes de servicio actualizados.");
            guardarPlataforma();
        } catch (IllegalArgumentException ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    // ----------------------------------------------------
    // 4) Gestión de eventos
    // ----------------------------------------------------

    private void gestionarEventos() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- Gestión de eventos ---");
            System.out.println("1) Listar todos los eventos");
            System.out.println("2) Listar eventos cancelados");
            System.out.println("3) Cancelar evento por irregularidad");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");

            switch (op) {
                case 1:
                    listarEventos(false);
                    break;
                case 2:
                    listarEventos(true);
                    break;
                case 3:
                    cancelarEventoPorIrregularidad();
                    break;
                case 0:
                    volver = true;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }
    }

    private void listarEventos(boolean soloCancelados) {
        ArrayList<Evento> eventos = this.plataforma.getEventos();
        if (eventos.isEmpty()) {
            System.out.println("No hay eventos registrados.");
            return;
        }
        System.out.println("\nListado de eventos:");
        for (int i = 0; i < eventos.size(); i = i + 1) {
            Evento e = eventos.get(i);
            boolean cancelado = e.estaCancelado();
            if (soloCancelados && !cancelado) {
                continue;
            }
            System.out.println((i + 1) + ") " + e.getNombre()
                    + " - Fecha: " + e.getFecha()
                    + " - Tipo: " + e.getTipo()
                    + " - Venue: " + (e.getVenue() == null ? "(sin venue)" : e.getVenue().getNombre())
                    + " - Cancelado: " + (cancelado ? "sí" : "no"));
        }
    }

    private void cancelarEventoPorIrregularidad() {
        ArrayList<Evento> eventos = this.plataforma.getEventos();
        if (eventos.isEmpty()) {
            System.out.println("No hay eventos registrados.");
            return;
        }
        System.out.println("\n--- Cancelar evento por irregularidad ---");
        for (int i = 0; i < eventos.size(); i = i + 1) {
            Evento e = eventos.get(i);
            System.out.println((i + 1) + ") " + e.getNombre()
                    + " - Fecha: " + e.getFecha()
                    + " - Cancelado: " + (e.estaCancelado() ? "sí" : "no"));
        }
        int idx = leerEntero("Seleccione el número del evento a cancelar: ");
        if (idx < 1 || idx > eventos.size()) {
            System.out.println("Selección inválida.");
            return;
        }
        Evento seleccionado = eventos.get(idx - 1);
        if (seleccionado.estaCancelado()) {
            System.out.println("El evento ya se encuentra cancelado.");
            return;
        }
        boolean ok = this.plataforma.cancelarEventoPorAdmin(seleccionado);
        if (ok) {
            System.out.println(
                    "Evento cancelado. Se han procesado los reembolsos correspondientes (menos costo de emisión).");
            guardarPlataforma();
        } else {
            System.out.println("No fue posible cancelar el evento.");
        }
    }

    // ----------------------------------------------------
    // 5) Estados financieros
    // ----------------------------------------------------

    private void verEstadosFinancieros() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- Estados financieros ---");
            System.out.println("1) Resumen global (servicio y emisión)");
            System.out.println("2) Por evento");
            System.out.println("3) Por organizador");
            System.out.println("4) Por rango de fechas (servicio)");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");

            switch (op) {
                case 1:
                    resumenGlobalFinanciero();
                    break;
                case 2:
                    financieroPorEvento();
                    break;
                case 3:
                    financieroPorOrganizador();
                    break;
                case 4:
                    financieroPorRangoFechas();
                    break;
                case 0:
                    volver = true;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }
    }

    private CalculadoraAdministrador crearCalculadoraAdmin() {
        ArrayList<Evento> eventos = this.plataforma.getEventos();
        return new CalculadoraAdministrador(eventos);
    }

    private void resumenGlobalFinanciero() {
        CalculadoraAdministrador calc = crearCalculadoraAdmin();
        double gananciaServ = calc.calcularGananciaServicioGlobal();
        double ingresoEmision = calc.calcularIngresoEmisionGlobal();

        System.out.println("\n--- Resumen global ---");
        System.out.println("Ganancia por servicio (todos los eventos): " + gananciaServ);
        System.out.println("Ingreso por emisión (todos los eventos): " + ingresoEmision);
    }

    private void financieroPorEvento() {
        ArrayList<Evento> eventos = this.plataforma.getEventos();
        if (eventos.isEmpty()) {
            System.out.println("No hay eventos registrados.");
            return;
        }
        System.out.println("\n--- Estados financieros por evento ---");
        for (int i = 0; i < eventos.size(); i = i + 1) {
            Evento e = eventos.get(i);
            System.out.println((i + 1) + ") " + e.getNombre() + " - Fecha: " + e.getFecha());
        }
        int idx = leerEntero("Seleccione el evento: ");
        if (idx < 1 || idx > eventos.size()) {
            System.out.println("Selección inválida.");
            return;
        }
        Evento seleccionado = eventos.get(idx - 1);
        CalculadoraAdministrador calc = crearCalculadoraAdmin();
        double gananciaServ = calc.calcularGananciaServicioPorEvento(seleccionado);
        double ingresoEmision = calc.calcularIngresoEmisionPorEvento(seleccionado);

        System.out.println("\nEvento: " + seleccionado.getNombre());
        System.out.println("Ganancia por servicio: " + gananciaServ);
        System.out.println("Ingreso por emisión: " + ingresoEmision);
    }

    private void financieroPorOrganizador() {
        // De nuevo, usamos la plataforma como fuente de organizadores compartida
        ArrayList<Organizador> orgs = this.plataforma.getOrganizadores();
        if (orgs.isEmpty()) {
            System.out.println("No hay organizadores registrados.");
            return;
        }
        System.out.println("\n--- Estados financieros por organizador ---");
        for (int i = 0; i < orgs.size(); i = i + 1) {
            Organizador o = orgs.get(i);
            System.out.println((i + 1) + ") " + o.getLogin() + " - " + o.getNombre()
                    + " - Aprobado: " + (o.isAprobado() ? "sí" : "no"));
        }
        int idx = leerEntero("Seleccione el organizador: ");
        if (idx < 1 || idx > orgs.size()) {
            System.out.println("Selección inválida.");
            return;
        }
        Organizador seleccionado = orgs.get(idx - 1);
        CalculadoraAdministrador calc = crearCalculadoraAdmin();
        double gananciaServ = calc.calcularGananciaServicioPorOrganizador(seleccionado);
        double ingresoEmision = calc.calcularIngresoEmisionPorOrganizador(seleccionado);

        System.out.println("\nOrganizador: " + seleccionado.getLogin());
        System.out.println("Ganancia por servicio (sus eventos): " + gananciaServ);
        System.out.println("Ingreso por emisión (sus eventos): " + ingresoEmision);
    }

    private void financieroPorRangoFechas() {
        System.out.println("\n--- Ganancia por servicio en rango de fechas ---");
        Date desde = leerFecha("Fecha inicial");
        Date hasta = leerFecha("Fecha final");
        if (hasta.before(desde)) {
            System.out.println("La fecha final no puede ser anterior a la inicial.");
            return;
        }
        CalculadoraAdministrador calc = crearCalculadoraAdmin();
        double gananciaServ = calc.calcularGananciaServicioPorRango(desde, hasta);
        System.out.println("Ganancia por servicio entre " + desde + " y " + hasta + ": " + gananciaServ);
    }

    // ----------------------------------------------------
    // 6) Marketplace de reventa (vista administrador)
    // ----------------------------------------------------

    private void administrarMarketplace() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- Marketplace de reventa (Administrador) ---");
            System.out.println("1) Ver ofertas activas");
            System.out.println("2) Eliminar oferta publicada");
            System.out.println("3) Ver log de registros");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");

            switch (op) {
                case 1:
                    verOfertasReventaAdmin();
                    break;
                case 2:
                    eliminarOfertaReventaAdmin();
                    break;
                case 3:
                    verLogMarketplace();
                    break;
                case 0:
                    volver = true;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }
    }

    private void verOfertasReventaAdmin() {
        System.out.println("\n--- Ofertas activas de reventa ---");
        ArrayList<OfertaReventa> ofertas = this.plataforma.getOfertasReventaActivas();
        if (ofertas.isEmpty()) {
            System.out.println("No hay ofertas activas.");
            return;
        }
        for (int i = 0; i < ofertas.size(); i = i + 1) {
            OfertaReventa o = ofertas.get(i);
            System.out.println((i + 1) + ") " + o.toString());
        }
    }

    private void eliminarOfertaReventaAdmin() {
        System.out.println("\n--- Eliminar oferta de reventa ---");
        int idOferta = leerEntero("ID de la oferta a eliminar: ");
        boolean ok = this.plataforma.eliminarOfertaReventaPorAdmin(this.adminActual, idOferta);
        if (ok) {
            System.out.println("Oferta eliminada por el administrador. Quedará registro en el log.");
            guardarPlataforma();
        } else {
            System.out.println("No se pudo eliminar la oferta (no existe o no está activa).");
        }
    }

    private void verLogMarketplace() {
        System.out.println("\n--- Log del Marketplace de reventa ---");
        ArrayList<RegistroMarketplace> registros = this.plataforma.consultarLogMarketplace(this.adminActual);
        if (registros.isEmpty()) {
            System.out.println("No hay registros en el log del marketplace.");
            return;
        }
        for (int i = 0; i < registros.size(); i = i + 1) {
            RegistroMarketplace r = registros.get(i);
            System.out.println((i + 1) + ") " + r.toString());
        }
    }

    // ----------------------------------------------------
    // 7) Reembolsos excepcionales (manuales)
    // ----------------------------------------------------

    private void procesarReembolsoExcepcional() {
        System.out.println("\n--- Reembolso excepcional ---");
        String login = leerTextoObligatorio("Login del cliente a reembolsar: ");
        Usuario u = this.plataforma.buscarUsuarioPorLogin(login);
        if (!(u instanceof Cliente)) {
            System.out.println("El usuario no existe o no es un cliente.");
            return;
        }
        Cliente cliente = (Cliente) u;
        double monto = leerDouble("Monto a acreditar: ");
        if (monto <= 0.0) {
            System.out.println("El monto debe ser positivo.");
            return;
        }
        String motivo = leerTexto("Motivo del reembolso (texto libre): ");
        boolean ok = this.adminActual.acreditarReembolso(cliente, monto, motivo);
        if (ok) {
            System.out.println("Reembolso acreditado. Nuevo saldo del cliente: " + cliente.getSaldoVirtual());
            guardarPlataforma();
        } else {
            System.out.println("No se pudo acreditar el reembolso.");
        }
    }
}
