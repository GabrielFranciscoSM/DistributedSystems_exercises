import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.Scanner;
import modelos.*;

public class ClienteDonaciones {
    public static void main(String[] args) {
        if (System.getSecurityManager() == null) {
            System.setSecurityManager(new SecurityManager());
        }

        ejecutarModoInteractivo();
    }

    private static void ejecutarModoInteractivo() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Cliente Donaciones (modo interactivo) ===");

        String registryHost = leerTextoNoVacio(scanner, "Host del registry [localhost]: ", "localhost");
        String bindingActual = leerTextoNoVacio(scanner, "Replica inicial [Replica1]: ", "Replica1");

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
                    case "5" -> {
                        try {
                            Registry registry = LocateRegistry.getRegistry(registryHost, 1099);
                            String[] vinculaciones = registry.list();
                            System.out.println("\n--- Réplicas disponibles en el registro ---");
                            if (vinculaciones.length == 0) {
                                System.out.println("(Ninguna)");
                            } else {
                                for (String r : vinculaciones) {
                                    System.out.println(" - " + r);
                                }
                            }
                            System.out.println("-------------------------------------------");
                        } catch (Exception e) {
                            System.err.println("No se pudo obtener la lista del registro: " + e.getMessage());
                        }
                        bindingActual = leerTextoNoVacio(scanner, "Escriba la nueva réplica activa: ", null);
                    }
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