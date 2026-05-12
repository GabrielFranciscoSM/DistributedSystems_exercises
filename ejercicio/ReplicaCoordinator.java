import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface ReplicaCoordinator extends Remote {
    RegistroResult registrarEntidadInterna(EntidadRequest request) throws RemoteException;

    boolean contieneEntidad(String idEntidad) throws RemoteException;

    String obtenerReplicaAsignada(String idEntidad) throws RemoteException;

    int getCargaLocal() throws RemoteException;

    double obtenerSubtotalLocal() throws RemoteException;

    List<String> obtenerDonantesLocales() throws RemoteException;
}