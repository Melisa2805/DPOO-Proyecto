package consola;

import java.util.ArrayList;
import java.util.Date;
import java.util.Scanner;

import eventos.Evento;
import eventos.Localidad;
import marketplace.Contraoferta;
import marketplace.OfertaReventa;
import persistencia.PersistenciaArchivo;
import sistema.Plataforma;
import tiquetes.Tiquete;
import tiquetes.TiqueteBasico;
import tiquetes.TiqueteMultiple;
import transacciones.Transaccion;
import usuarios.Cliente;
import usuarios.Comprador;
import usuarios.Usuario;

public class ConsolaCliente {

    private static final String CARPETA_DATOS = "data/plataforma";

    private Plataforma plataforma;
    private Cliente clienteActual;
    private Scanner scanner;

    public static void main(String[] args) {
        ConsolaCliente app = new ConsolaCliente();
        app.ejecutar();
    }

    public ConsolaCliente() {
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
        System.out.println("=== Boletamaster - Consola Cliente ===");
        if (!autenticarCliente()) {
            System.out.println("No fue posible autenticarse. Saliendo...");
            this.scanner.close();
            return;
        }

        boolean continuar = true;
        while (continuar) {
            mostrarMenuPrincipal();
            int opcion = leerEntero("Seleccione una opción: ");
            switch (opcion) {
                case 1:
                    listarEventos();
                    break;
                case 2:
                    comprarTiquetes();
                    break;
                case 3:
                    verTransacciones();
                    break;
                case 4:
                    verSaldo();
                    break;
                case 5:
                    recargarSaldo();
                    break;
                case 6:
                    usarMarketplaceReventa();
                    break;
                case 7:
                    transferirTiquetePropio();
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
        this.scanner.close();
    }

    // ----------------------------------------------------
    // Autenticación
    // ----------------------------------------------------

    private boolean autenticarCliente() {
        System.out.println("\n--- Autenticación de Cliente ---");
        System.out.println("1) Iniciar sesión");
        System.out.println("2) Registrarse como nuevo comprador");
        int opcion = leerEntero("Seleccione: ");

        if (opcion == 2) {
            registrarNuevoComprador();
        }

        for (int intentos = 0; intentos < 3; intentos = intentos + 1) {
            String login = leerTexto("Login: ");
            String password = leerTexto("Password: ");
            Usuario u = plataforma.buscarUsuarioPorLogin(login);
            if (u instanceof Cliente) {
                if (u.autenticar(password)) {
                    this.clienteActual = (Cliente) u;
                    System.out.println("Autenticación exitosa. Bienvenido, " + u.getNombre());
                    return true;
                }
            }
            System.out.println("Credenciales inválidas.");
        }
        return false;
    }

    private void registrarNuevoComprador() {
        System.out.println("\n--- Registro de nuevo comprador ---");
        String login = leerTextoObligatorio("Nuevo login: ");
        String password = leerTextoObligatorio("Password: ");
        String nombre = leerTexto("Nombre (opcional): ");
        try {
            Comprador c = new Comprador(login, password, nombre);
            boolean ok = this.plataforma.registrarComprador(c);
            if (ok) {
                System.out.println("Comprador registrado con éxito. Ahora inicie sesión.");
                // Persistimos de inmediato para que las otras consolas vean al nuevo comprador
                guardarPlataforma();
            } else {
                System.out.println("No se pudo registrar el comprador (login duplicado u otro problema).");
            }
        } catch (IllegalArgumentException ex) {
            System.out.println("Error al registrar comprador: " + ex.getMessage());
        }
    }

    // ----------------------------------------------------
    // Menú principal y helpers simples
    // ----------------------------------------------------

    private void mostrarMenuPrincipal() {
        System.out.println("\n--- Menú Cliente ---");
        System.out.println("1) Listar eventos disponibles");
        System.out.println("2) Comprar tiquetes");
        System.out.println("3) Ver transacciones");
        System.out.println("4) Ver saldo");
        System.out.println("5) Recargar saldo");
        System.out.println("6) Marketplace de reventa");
        System.out.println("7) Transferir tiquete a otro usuario");
        System.out.println("0) Salir");
    }

    private int leerEntero(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String linea = scanner.nextLine();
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
            try {
                return Double.parseDouble(linea.trim());
            } catch (NumberFormatException ex) {
                System.out.println("Ingrese un número válido (puede tener decimales).");
            }
        }
    }

    private String leerTexto(String mensaje) {
        System.out.print(mensaje);
        return scanner.nextLine();
    }

    private String leerTextoObligatorio(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String linea = scanner.nextLine();
            if (linea != null && !linea.trim().isEmpty()) {
                return linea.trim();
            }
            System.out.println("El valor no puede ser vacío.");
        }
    }

    // ----------------------------------------------------
    // Funcionalidades de cliente
    // ----------------------------------------------------

    private void listarEventos() {
        System.out.println("\n--- Eventos en la plataforma ---");
        ArrayList<Evento> eventos = plataforma.getEventos();
        if (eventos.isEmpty()) {
            System.out.println("No hay eventos registrados.");
            return;
        }
        Date ahora = new Date();
        for (int i = 0; i < eventos.size(); i = i + 1) {
            Evento e = eventos.get(i);
            String estadoTexto;
            if (e.estaCancelado()) {
                estadoTexto = "CANCELADO";
            } else if (e.estaExpirado(ahora)) {
                estadoTexto = "FINALIZADO";
            } else {
                estadoTexto = "VIGENTE";
            }
            System.out.println((i + 1) + ") " + e.getNombre()
                    + " | Fecha: " + e.getFecha()
                    + " | Tipo: " + e.getTipo()
                    + " | Venue: " + (e.getVenue() == null ? "(sin venue)" : e.getVenue().getNombre())
                    + " | Vendido: " + String.format("%.2f", e.getPorcentajeVendidoGlobal()) + "%"
                    + " | Estado: " + estadoTexto);
        }
    }

    private Evento seleccionarEvento() {
        ArrayList<Evento> eventos = plataforma.getEventos();
        if (eventos.isEmpty()) {
            System.out.println("No hay eventos disponibles.");
            return null;
        }
        listarEventos();
        int idx = leerEntero("Seleccione el número del evento: ");
        if (idx < 1 || idx > eventos.size()) {
            System.out.println("Selección inválida.");
            return null;
        }
        return eventos.get(idx - 1);
    }

    private void comprarTiquetes() {
        System.out.println("\n--- Compra de tiquetes ---");
        Evento e = seleccionarEvento();
        if (e == null) {
            return;
        }
        if (e.estaCancelado() || e.estaExpirado(new Date())) {
            System.out.println("El evento está cancelado o expirado. No se pueden comprar tiquetes.");
            return;
        }

        Transaccion tx = plataforma.iniciarTransaccion(clienteActual);
        boolean seguir = true;
        while (seguir) {
            System.out.println("\n1) Agregar tiquete básico");
            System.out.println("2) Finalizar compra y pagar con saldo");
            System.out.println("3) Finalizar compra y pagar por pasarela");
            System.out.println("0) Cancelar transacción");
            int op = leerEntero("Opción: ");

            if (op == 1) {
                agregarTiqueteBasicoACompra(tx, e);
            } else if (op == 2) {
                if (plataforma.pagarTransaccionSaldo(tx, clienteActual)) {
                    System.out.println("Compra pagada con saldo. Total: " + tx.getTotalPagado());
                    guardarPlataforma();
                } else {
                    System.out.println("No se pudo pagar con saldo. Verifique fondos o disponibilidad.");
                }
                seguir = false;
            } else if (op == 3) {
                if (plataforma.pagarTransaccionPasarela(tx)) {
                    System.out.println("Compra pagada por pasarela. Total: " + tx.getTotalPagado());
                    guardarPlataforma();
                } else {
                    System.out.println("No se pudo procesar el pago por pasarela.");
                }
                seguir = false;
            } else if (op == 0) {
                boolean ok = tx.cancelarAntesDePagar();
                if (ok) {
                    System.out.println("Transacción cancelada.");
                } else {
                    System.out.println("No se pudo cancelar la transacción.");
                }
                seguir = false;
            } else {
                System.out.println("Opción inválida.");
            }
        }
    }

    private void agregarTiqueteBasicoACompra(Transaccion tx, Evento e) {
        System.out.println("\n--- Agregar tiquete ---");
        ArrayList<Localidad> locs = e.getLocalidades();
        if (locs.isEmpty()) {
            System.out.println("El evento no tiene localidades configuradas.");
            return;
        }
        for (int i = 0; i < locs.size(); i = i + 1) {
            Localidad l = locs.get(i);
            System.out.println((i + 1) + ") " + l.getNombre()
                    + " | Capacidad: " + l.getCapacidad()
                    + " | Base: " + l.getPrecioBase()
                    + " | Numerada: " + (l.esNumerada() ? "sí" : "no"));
        }
        int idx = leerEntero("Seleccione la localidad: ");
        if (idx < 1 || idx > locs.size()) {
            System.out.println("Selección inválida.");
            return;
        }
        Localidad seleccionada = locs.get(idx - 1);

        Integer asientoOpt = null;
        if (seleccionada.esNumerada()) {
            int asiento = leerEntero("Número de asiento: ");
            asientoOpt = Integer.valueOf(asiento);
        }

        boolean ok = plataforma.agregarTiqueteBasico(tx, clienteActual, e, seleccionada.getNombre(), asientoOpt);
        if (ok) {
            System.out.println("Tiquete agregado a la transacción.");
        } else {
            System.out.println("No se pudo agregar el tiquete (tope, asiento ocupado, evento vencido/cancelado, etc.).");
        }
    }

    private void verTransacciones() {
        System.out.println("\n--- Mis transacciones de compra ---");
        String login = this.clienteActual.getLogin();
        ArrayList<Transaccion> todas = plataforma.getTransacciones();
        ArrayList<Transaccion> mias = new ArrayList<Transaccion>();

        for (int i = 0; i < todas.size(); i = i + 1) {
            Transaccion t = todas.get(i);
            if (login.equals(t.getCompradorLogin())) {
                mias.add(t);
            }
        }

        if (mias.isEmpty()) {
            System.out.println("No tiene transacciones registradas.");
            return;
        }

        for (int i = 0; i < mias.size(); i = i + 1) {
            Transaccion t = mias.get(i);
            System.out.println((i + 1) + ") " + t.toString());
        }
    }

    private void verSaldo() {
        System.out.println("\nSaldo actual: " + clienteActual.getSaldoVirtual());
    }

    private void recargarSaldo() {
        System.out.println("\n--- Recargar saldo ---");
        double monto = leerDouble("Monto a recargar: ");
        if (monto <= 0.0) {
            System.out.println("El monto debe ser positivo.");
            return;
        }
        clienteActual.depositarSaldo(monto);
        System.out.println("Saldo recargado. Nuevo saldo: " + clienteActual.getSaldoVirtual());
        guardarPlataforma();
    }

    // ----------------------------------------------------
    // Transferencia directa de tiquetes (requerimiento P1)
    // ----------------------------------------------------

    private void transferirTiquetePropio() {
        System.out.println("\n--- Transferir tiquete básico ---");

        ArrayList<TiqueteBasico> propios = obtenerTiquetesBasicosDelCliente();
        if (propios.isEmpty()) {
            System.out.println("No se encontraron tiquetes básicos a su nombre.");
            return;
        }

        System.out.println("Tiquetes actualmente a su nombre:");
        for (int i = 0; i < propios.size(); i = i + 1) {
            TiqueteBasico tb = propios.get(i);
            System.out.println((i + 1) + ") ID=" + tb.getIdUnico()
                    + " | Evento=" + tb.getEvento().getNombre()
                    + " | Fecha=" + tb.getEvento().getFecha()
                    + " | Localidad=" + tb.getLocalidad().getNombre());
        }

        int idTiq = leerEntero("Ingrese el ID del tiquete a transferir: ");
        TiqueteBasico seleccionado = buscarTiqueteBasicoPorId(idTiq);
        if (seleccionado == null) {
            System.out.println("No se encontró un tiquete básico con ese ID a su nombre.");
            return;
        }

        String loginNuevo = leerTextoObligatorio("Login del nuevo dueño: ");
        String password = leerTextoObligatorio("Confirme su contraseña para autorizar la transferencia: ");

        boolean ok = plataforma.transferirTiqueteBasico(seleccionado, clienteActual, password, loginNuevo);
        if (ok) {
            System.out.println("Tiquete transferido correctamente al usuario " + loginNuevo + ".");
            guardarPlataforma();
        } else {
            System.out.println("No se pudo transferir el tiquete (no transferible, vencido, credenciales inválidas o receptor inválido).");
        }
    }

    // ----------------------------------------------------
    // Marketplace de reventa (vista cliente)
    // ----------------------------------------------------

    private void usarMarketplaceReventa() {
        boolean seguir = true;
        while (seguir) {
            System.out.println("\n--- Marketplace de reventa ---");
            System.out.println("1) Ver ofertas activas");
            System.out.println("2) Publicar oferta");
            System.out.println("3) Cancelar oferta propia");
            System.out.println("4) Comprar oferta");
            System.out.println("5) Registrar contraoferta");
            System.out.println("6) Ver mis ofertas y contraofertas");
            System.out.println("7) Aceptar contraoferta recibida");
            System.out.println("8) Rechazar contraoferta recibida");
            System.out.println("0) Volver");
            int op = leerEntero("Opción: ");

            switch (op) {
                case 1:
                    verOfertasReventa();
                    break;
                case 2:
                    publicarOfertaReventa();
                    break;
                case 3:
                    cancelarOfertaReventa();
                    break;
                case 4:
                    comprarOfertaReventa();
                    break;
                case 5:
                    contraofertar();
                    break;
                case 6:
                    verMisOfertasConContraofertas();
                    break;
                case 7:
                    aceptarContraoferta();
                    break;
                case 8:
                    rechazarContraoferta();
                    break;
                case 0:
                    seguir = false;
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        }
    }

    private void verOfertasReventa() {
        System.out.println("\n--- Ofertas activas ---");
        ArrayList<OfertaReventa> ofertas = plataforma.getOfertasReventaActivas();
        if (ofertas.isEmpty()) {
            System.out.println("No hay ofertas activas.");
            return;
        }
        for (int i = 0; i < ofertas.size(); i = i + 1) {
            OfertaReventa oferta = ofertas.get(i);
            System.out.println((i + 1) + ") " + oferta.toString());
        }
    }

    /**
     * Helper: obtiene todos los tiquetes básicos cuyo titular actual
     * es el login del cliente, recorriendo TODAS las transacciones de la plataforma.
     * Esto permite incluir tiquetes obtenidos por reventa o transferencia.
     */
    private ArrayList<TiqueteBasico> obtenerTiquetesBasicosDelCliente() {
        ArrayList<TiqueteBasico> resultado = new ArrayList<TiqueteBasico>();
        String login = this.clienteActual.getLogin();
        ArrayList<Transaccion> todas = this.plataforma.getTransacciones();

        for (int i = 0; i < todas.size(); i = i + 1) {
            Transaccion tx = todas.get(i);
            ArrayList<Tiquete> lista = tx.getTiquetes();
            for (int j = 0; j < lista.size(); j = j + 1) {
                Tiquete t = lista.get(j);
                if (t instanceof TiqueteBasico) {
                    TiqueteBasico tb = (TiqueteBasico) t;
                    if (login.equals(tb.getTitularLogin())) {
                        resultado.add(tb);
                    }
                } else if (t instanceof TiqueteMultiple) {
                    TiqueteMultiple pack = (TiqueteMultiple) t;
                    ArrayList<TiqueteBasico> items = pack.getItems();
                    for (int k = 0; k < items.size(); k = k + 1) {
                        TiqueteBasico tb = items.get(k);
                        if (login.equals(tb.getTitularLogin())) {
                            resultado.add(tb);
                        }
                    }
                }
            }
        }
        return resultado;
    }

    private TiqueteBasico buscarTiqueteBasicoPorId(int idTiquete) {
        ArrayList<TiqueteBasico> todos = obtenerTiquetesBasicosDelCliente();
        for (int i = 0; i < todos.size(); i = i + 1) {
            TiqueteBasico tb = todos.get(i);
            if (tb.getIdUnico() == idTiquete) {
                return tb;
            }
        }
        return null;
    }

    private boolean listaContieneTiquete(ArrayList<TiqueteBasico> lista, int idTiquete) {
        for (int i = 0; i < lista.size(); i = i + 1) {
            if (lista.get(i).getIdUnico() == idTiquete) {
                return true;
            }
        }
        return false;
    }

    private void publicarOfertaReventa() {
        System.out.println("\n--- Publicar oferta de reventa ---");
        System.out.println("Ingrese los IDs de los tiquetes básicos que quiere vender en ESTA oferta.");
        System.out.println("Escriba 0 cuando haya terminado de agregar tiquetes.\n");

        ArrayList<TiqueteBasico> tiqs = new ArrayList<TiqueteBasico>();

        while (true) {
            int idTiquete = leerEntero("ID de tiquete (0 para terminar): ");
            if (idTiquete == 0) {
                break;
            }
            TiqueteBasico tb = buscarTiqueteBasicoPorId(idTiquete);
            if (tb == null) {
                System.out.println("No se encontró un tiquete básico con ese ID a su nombre.");
            } else if (listaContieneTiquete(tiqs, idTiquete)) {
                System.out.println("Ese tiquete ya fue agregado a la oferta.");
            } else {
                tiqs.add(tb);
                System.out.println("Tiquete " + idTiquete + " agregado a la oferta.");
            }
        }

        if (tiqs.isEmpty()) {
            System.out.println("No se agregó ningún tiquete. Oferta cancelada.");
            return;
        }

        double precio = leerDouble("Precio sugerido por el paquete de tiquetes: ");
        if (precio <= 0.0) {
            System.out.println("El precio sugerido debe ser positivo.");
            return;
        }
        OfertaReventa oferta = plataforma.publicarOfertaReventa(clienteActual, tiqs, precio);
        if (oferta == null) {
            System.out.println("No se pudo publicar la oferta (tiquete no transferible, vencido o ya en oferta).");
        } else {
            System.out.println("Oferta publicada: " + oferta.toString());
            guardarPlataforma();
        }
    }

    private void cancelarOfertaReventa() {
        System.out.println("\n--- Cancelar oferta propia ---");
        int idOferta = leerEntero("ID de la oferta: ");
        boolean ok = plataforma.cancelarOfertaReventaPorVendedor(clienteActual, idOferta);
        if (ok) {
            System.out.println("Oferta cancelada.");
            guardarPlataforma();
        } else {
            System.out.println("No se pudo cancelar la oferta.");
        }
    }

    private void comprarOfertaReventa() {
        System.out.println("\n--- Comprar oferta de reventa ---");
        int idOferta = leerEntero("ID de la oferta: ");
        System.out.println("¿Usar saldo virtual? (1 = Sí, 2 = No/pasarela)");
        int op = leerEntero("Opción: ");
        boolean usarSaldo = (op == 1);
        boolean ok = plataforma.comprarOfertaReventa(clienteActual, idOferta, usarSaldo);
        if (ok) {
            System.out.println("Compra realizada con éxito.");
            guardarPlataforma();
        } else {
            System.out.println("No se pudo completar la compra.");
        }
    }

    private void contraofertar() {
        System.out.println("\n--- Registrar contraoferta ---");
        int idOferta = leerEntero("ID de la oferta: ");
        double precio = leerDouble("Precio propuesto: ");
        if (precio <= 0.0) {
            System.out.println("El precio propuesto debe ser positivo.");
            return;
        }
        Contraoferta c = plataforma.registrarContraofertaReventa(clienteActual, idOferta, precio);
        if (c == null) {
            System.out.println("No se pudo registrar la contraoferta.");
        } else {
            System.out.println("Contraoferta registrada: " + c.toString());
            guardarPlataforma();
        }
    }

    private void verMisOfertasConContraofertas() {
        System.out.println("\n--- Mis ofertas y sus contraofertas ---");
        ArrayList<OfertaReventa> ofertas = plataforma.getOfertasReventaActivas();
        String login = clienteActual.getLogin();
        int contador = 0;

        for (int i = 0; i < ofertas.size(); i = i + 1) {
            OfertaReventa o = ofertas.get(i);
            if (!login.equals(o.getVendedorLogin())) {
                continue;
            }
            contador = contador + 1;

            System.out.println("\nOferta ID " + o.getId()
                    + " | Precio sugerido: " + o.getPrecioSugerido()
                    + " | Estado: " + o.getEstado()
                    + " | #Tiquetes: " + o.getTiquetes().size());

            ArrayList<Contraoferta> cs = o.getContraofertas();
            if (cs.isEmpty()) {
                System.out.println("   (Sin contraofertas registradas)");
            } else {
                System.out.println("   Contraofertas:");
                for (int j = 0; j < cs.size(); j = j + 1) {
                    Contraoferta c = cs.get(j);
                    System.out.println("   - ID " + c.getId()
                            + " | Comprador: " + c.getCompradorLogin()
                            + " | Precio: " + c.getPrecioPropuesto()
                            + " | Estado: " + c.getEstado());
                }
            }
        }

        if (contador == 0) {
            System.out.println("No tiene ofertas activas en el marketplace.");
        }
    }

    private void aceptarContraoferta() {
        System.out.println("\n--- Aceptar contraoferta ---");
        int idOferta = leerEntero("ID de la oferta: ");
        int idContraoferta = leerEntero("ID de la contraoferta a aceptar: ");
        System.out.println("¿El comprador pagará con saldo en la plataforma? (1 = Sí, 2 = No/pasarela)");
        int op = leerEntero("Opción: ");
        boolean usarSaldoComprador = (op == 1);

        boolean ok = plataforma.aceptarContraofertaReventa(clienteActual, idOferta, idContraoferta, usarSaldoComprador);
        if (ok) {
            System.out.println("Contraoferta aceptada y venta registrada correctamente.");
            guardarPlataforma();
        } else {
            System.out.println("No se pudo aceptar la contraoferta (valide IDs, estado de la oferta/contraoferta o saldo del comprador).");
        }
    }

    private void rechazarContraoferta() {
        System.out.println("\n--- Rechazar contraoferta ---");
        int idOferta = leerEntero("ID de la oferta: ");
        int idContraoferta = leerEntero("ID de la contraoferta a rechazar: ");

        boolean ok = plataforma.rechazarContraofertaReventa(clienteActual, idOferta, idContraoferta);
        if (ok) {
            System.out.println("Contraoferta rechazada correctamente.");
            guardarPlataforma();
        } else {
            System.out.println("No se pudo rechazar la contraoferta (valide IDs o estado actual).");
        }
    }
}
