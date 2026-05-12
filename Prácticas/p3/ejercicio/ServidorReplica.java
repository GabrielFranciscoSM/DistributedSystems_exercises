import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class ServidorReplica {
    public static void main(String[] args) {
        if (System.getSecurityManager() == null) {
            System.setSecurityManager(new SecurityManager());
        }

        if (args.length < 4) {
            System.err.println("Uso: ServidorReplica <replicaId> <bindingName> <registryHost> <registryPort> [peerBindingNames...]");
            return;
        }

        String replicaId = args[0];
        String bindingName = args[1];
        String registryHost = args[2];
        int registryPort = Integer.parseInt(args[3]);
        
        java.util.List<String> peerBindingNames = new java.util.ArrayList<>();
        for (int i = 4; i < args.length; i++) {
            peerBindingNames.add(args[i]);
        }

        try {
            ReplicaDonaciones servicio = new ReplicaDonaciones(replicaId, bindingName, registryHost, registryPort, peerBindingNames);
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