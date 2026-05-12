import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class ServidorReplica {
    public static void main(String[] args) {
        if (System.getSecurityManager() == null) {
            System.setSecurityManager(new SecurityManager());
        }

        if (args.length < 4) {
            System.err.println("Uso: ServidorReplica <replicaId> <bindingName> <peerBindingName> <registryHost> [registryPort]");
            return;
        }

        String replicaId = args[0];
        String bindingName = args[1];
        String peerBindingName = args[2];
        String registryHost = args[3];
        int registryPort = args.length >= 5 ? Integer.parseInt(args[4]) : 1099;

        try {
            ReplicaDonaciones servicio = new ReplicaDonaciones(replicaId, peerBindingName, registryHost, registryPort);
            DonacionesService stub = (DonacionesService) UnicastRemoteObject.exportObject(servicio, 0);
            Registry registry = LocateRegistry.getRegistry(registryHost, registryPort);
            registry.rebind(bindingName, stub);
            System.out.println("[" + replicaId + "] réplica publicada con nombre " + bindingName);
        } catch (Exception exception) {
            System.err.println("Error al arrancar la réplica " + replicaId + ":");
            exception.printStackTrace();
        }
    }
}