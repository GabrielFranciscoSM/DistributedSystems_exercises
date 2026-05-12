import java.rmi.registry.LocateRegistry;

public class RegistryLauncher {
    public static void main(String[] args) {
        if (System.getSecurityManager() == null) {
            System.setSecurityManager(new SecurityManager());
        }

        int registryPort = args.length >= 1 ? Integer.parseInt(args[0]) : 1099;

        try {
            LocateRegistry.createRegistry(registryPort);
            System.out.println("Registry RMI creado en el puerto " + registryPort);

            // Mantenemos vivo el proceso para que el registro siga disponible.
            Thread.currentThread().join();
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        } catch (Exception exception) {
            System.err.println("No fue posible crear el registry RMI:");
            exception.printStackTrace();
        }
    }
}