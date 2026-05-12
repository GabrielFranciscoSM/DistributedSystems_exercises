import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import modelos.*;

public interface DonacionesService extends Remote {
    RegistroResult registrarEntidad(EntidadRequest request) throws RemoteException;

    OperacionResult depositarDonacion(String idEntidad, double cantidad) throws RemoteException;

    ConsultaResult consultarTotalDonado(String idEntidad) throws RemoteException;

    ListaDonantesResult listarDonantes(String idEntidad) throws RemoteException;

    // Operaciones de coordinación entre réplicas (no usadas por cliente final).
    RegistroResult registrarEntidadInterna(EntidadRequest request) throws RemoteException;

    String getReplicaId() throws RemoteException;

    boolean contieneEntidad(String idEntidad) throws RemoteException;

    int getCargaLocal() throws RemoteException;

    double obtenerSubtotalLocal() throws RemoteException;

    List<String> obtenerDonantesLocales() throws RemoteException;

    // Métodos para Exclusión Mutua Distribuida
    void requestCS(long timestamp, String replicaSolicitante) throws RemoteException;

    void replyCS(String replicaQueResponde) throws RemoteException;
}