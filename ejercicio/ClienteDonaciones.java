import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.Scanner;

public class ClienteDonaciones {
    public static void main(String[] args) {
        if (System.getSecurityManager() == null) {
            System.setSecurityManager(new SecurityManager());
        }

        if (args.length == 0) {
            ejecutarModoInteractivo();
            return;
        }

        if (args.length < 4) {
            mostrarUso();
            return;
        }

        String comando = args[0];
        String registryHost = args[1];
        String bindingName = args[2];

        try {
            switch (comando) {
                case "demo" -> ejecutarDemo(registryHost, bindingName, args);
                case "alta" -> ejecutarAlta(registryHost, bindingName, args);
                case "deposito" -> ejecutarDeposito(registryHost, bindingName, args);
                case "consulta" -> ejecutarConsulta(registryHost, bindingName, args);
                case "listado" -> ejecutarListado(registryHost, bindingName, args);
                default -> mostrarUso();
            }
        } catch (Exception exception) {
            System.err.println("Error del cliente:");
            exception.printStackTrace();
        }
    }

    private static void ejecutarModoInteractivo() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Cliente Donaciones (modo interactivo) ===");

        String registryHost = leerTextoNoVacio(scanner, "Host del registry [localhost]: ", "localhost");
        String bindingActual = leerTextoNoVacio(scanner, "Replica inicial (ReplicaA/ReplicaB) [ReplicaA]: ", "ReplicaA");

        while (true) {
            System.out.println();
            System.out.println("Seleccione una opción:");
            System.out.println("1) Registrar entidad");
            System.out.println("2) Depositar donación");
            System.out.println("3) Consultar total donado");
            System.out.println("4) Listar donantes");
            System.out.println("5) Cambiar réplica activa (actual: " + bindingActual + ")");
            System.out.println("6) Salir");
            System.out.print("> ");

            String opcion = scanner.nextLine().trim();
            try {
                switch (opcion) {
                    case "1" -> {
                        String idEntidad = leerTextoNoVacio(scanner, "ID entidad: ", null);
                        String nombre = leerTextoNoVacio(scanner, "Nombre entidad: ", null);
                        RegistroResult registro = obtenerReplica(registryHost, bindingActual)
                                .registrarEntidad(new EntidadRequest(idEntidad, nombre));
                        imprimirRegistro(registro);
                        if (registro.getReplicaAsignada() != null && !registro.getReplicaAsignada().isBlank()) {
                            bindingActual = registro.getReplicaAsignada();
                        }
                    }
                    case "2" -> {
                        String idEntidad = leerTextoNoVacio(scanner, "ID entidad: ", null);
                        double cantidad = leerDoublePositivo(scanner, "Cantidad a donar: ");
                        OperacionResult operacion = obtenerReplica(registryHost, bindingActual)
                                .depositarDonacion(idEntidad, cantidad);
                        imprimirOperacion(operacion);
                        if (operacion.getReplicaAsignada() != null && !operacion.getReplicaAsignada().isBlank()) {
                            bindingActual = operacion.getReplicaAsignada();
                        }
                    }
                    case "3" -> {
                        String idEntidad = leerTextoNoVacio(scanner, "ID entidad: ", null);
                        ConsultaResult consulta = obtenerReplica(registryHost, bindingActual)
                                .consultarTotalDonado(idEntidad);
                        imprimirConsulta(consulta);
                        if (consulta.getReplicaAsignada() != null && !consulta.getReplicaAsignada().isBlank()) {
                            bindingActual = consulta.getReplicaAsignada();
                        }
                    }
                    case "4" -> {
                        String idEntidad = leerTextoNoVacio(scanner, "ID entidad: ", null);
                        ListaDonantesResult lista = obtenerReplica(registryHost, bindingActual)
                                .listarDonantes(idEntidad);
                        imprimirLista(lista);
                        if (lista.getReplicaAsignada() != null && !lista.getReplicaAsignada().isBlank()) {
                            bindingActual = lista.getReplicaAsignada();
                        }
                    }
                    case "5" -> bindingActual = leerTextoNoVacio(scanner,
                            "Nueva réplica activa (ReplicaA/ReplicaB): ", null);
                    case "6" -> {
                        System.out.println("Saliendo del cliente interactivo.");
                        return;
                    }
                    default -> System.out.println("Opción no válida. Elija 1-6.");
                }
            } catch (Exception exception) {
                System.err.println("Error durante la operación: " + exception.getMessage());
            }
        }
    }

    private static void ejecutarDemo(String registryHost, String bindingName, String[] args) throws Exception {
        if (args.length < 6) {
            mostrarUso();
            return;
        }

        String idEntidad = args[3];
        String nombre = args[4];
        double cantidad = Double.parseDouble(args[5]);

        RegistroResult registro = obtenerReplica(registryHost, bindingName)
                .registrarEntidad(new EntidadRequest(idEntidad, nombre));
        imprimirRegistro(registro);

        if (!registro.isAceptado()) {
            return;
        }

        DonacionesService replicaAsignada = obtenerReplica(registryHost, registro.getReplicaAsignada());
        OperacionResult operacion = replicaAsignada.depositarDonacion(idEntidad, cantidad);
        imprimirOperacion(operacion);

        ConsultaResult consulta = replicaAsignada.consultarTotalDonado(idEntidad);
        imprimirConsulta(consulta);

        ListaDonantesResult lista = replicaAsignada.listarDonantes(idEntidad);
        imprimirLista(lista);
    }

    private static void ejecutarAlta(String registryHost, String bindingName, String[] args) throws Exception {
        if (args.length < 5) {
            mostrarUso();
            return;
        }

        String idEntidad = args[3];
        String nombre = args[4];
        RegistroResult registro = obtenerReplica(registryHost, bindingName)
                .registrarEntidad(new EntidadRequest(idEntidad, nombre));
        imprimirRegistro(registro);
    }

    private static void ejecutarDeposito(String registryHost, String bindingName, String[] args) throws Exception {
        if (args.length < 5) {
            mostrarUso();
            return;
        }

        String idEntidad = args[3];
        double cantidad = Double.parseDouble(args[4]);
        OperacionResult operacion = obtenerReplica(registryHost, bindingName)
                .depositarDonacion(idEntidad, cantidad);
        imprimirOperacion(operacion);
    }

    private static void ejecutarConsulta(String registryHost, String bindingName, String[] args) throws Exception {
        if (args.length < 4) {
            mostrarUso();
            return;
        }

        String idEntidad = args[3];
        ConsultaResult consulta = obtenerReplica(registryHost, bindingName).consultarTotalDonado(idEntidad);
        imprimirConsulta(consulta);
    }

    private static void ejecutarListado(String registryHost, String bindingName, String[] args) throws Exception {
        if (args.length < 4) {
            mostrarUso();
            return;
        }

        String idEntidad = args[3];
        ListaDonantesResult lista = obtenerReplica(registryHost, bindingName).listarDonantes(idEntidad);
        imprimirLista(lista);
    }

    private static DonacionesService obtenerReplica(String registryHost, String bindingName) throws Exception {
        Registry registry = LocateRegistry.getRegistry(registryHost, 1099);
        return (DonacionesService) registry.lookup(bindingName);
    }

    private static void imprimirRegistro(RegistroResult registro) {
        System.out.println(registro.getMensaje());
        System.out.println("Registro aceptado: " + registro.isAceptado());
        System.out.println("Replica asignada: " + registro.getReplicaAsignada());
        System.out.println("Carga de la replica asignada: " + registro.getCargaReplicaAsignada());
    }

    private static void imprimirOperacion(OperacionResult operacion) {
        System.out.println(operacion.getMensaje());
        System.out.println("Operacion aceptada: " + operacion.isAceptado());
        System.out.println("Replica asignada: " + operacion.getReplicaAsignada());
        System.out.println("Subtotal local: " + operacion.getSubtotalLocal());
    }

    private static void imprimirConsulta(ConsultaResult consulta) {
        System.out.println(consulta.getMensaje());
        System.out.println("Consulta aceptada: " + consulta.isAceptado());
        System.out.println("Replica asignada: " + consulta.getReplicaAsignada());
        System.out.println("Total donado: " + consulta.getTotalDonado());
    }

    private static void imprimirLista(ListaDonantesResult lista) {
        System.out.println(lista.getMensaje());
        System.out.println("Listado aceptado: " + lista.isAceptado());
        System.out.println("Replica asignada: " + lista.getReplicaAsignada());
        List<String> donantes = lista.getDonantes();
        System.out.println("Donantes: " + (donantes.isEmpty() ? "<vacío>" : String.join(", ", donantes)));
    }

    private static void mostrarUso() {
        System.out.println("Uso:");
        System.out.println("  ClienteDonaciones                 # modo interactivo");
        System.out.println("  ClienteDonaciones demo <host> <bindingReplicaInicial> <id> <nombre> <cantidad>");
        System.out.println("  ClienteDonaciones alta <host> <bindingReplica> <id> <nombre>");
        System.out.println("  ClienteDonaciones deposito <host> <bindingReplica> <id> <cantidad>");
        System.out.println("  ClienteDonaciones consulta <host> <bindingReplica> <id>");
        System.out.println("  ClienteDonaciones listado <host> <bindingReplica> <id>");
    }

    private static String leerTextoNoVacio(Scanner scanner, String prompt, String defaultValue) {
        while (true) {
            System.out.print(prompt);
            String texto = scanner.nextLine().trim();
            if (!texto.isEmpty()) {
                return texto;
            }
            if (defaultValue != null) {
                return defaultValue;
            }
            System.out.println("El valor no puede estar vacío.");
        }
    }

    private static double leerDoublePositivo(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String texto = scanner.nextLine().trim();
            try {
                double valor = Double.parseDouble(texto);
                if (valor > 0.0) {
                    return valor;
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("Introduzca un número positivo.");
        }
    }
}