import java.rmi.Remote;
import java.rmi.RemoteException;

public interface DonacionesService extends Remote {
    RegistroResult registrarEntidad(EntidadRequest request) throws RemoteException;

    OperacionResult depositarDonacion(String idEntidad, double cantidad) throws RemoteException;

    ConsultaResult consultarTotalDonado(String idEntidad) throws RemoteException;

    ListaDonantesResult listarDonantes(String idEntidad) throws RemoteException;
}