import java.rmi.Naming;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ReplicaDonaciones implements DonacionesService, ReplicaCoordinator {
    private final String replicaId;
    private final String peerBindingName;
    private final String registryHost;
    private final int registryPort;

    private final Map<String, EntidadRegistrada> entidades;
    private final Set<String> donantes;
    private double subtotalLocal;
    private ReplicaCoordinator peerCoordinator;

    public ReplicaDonaciones(String replicaId, String peerBindingName, String registryHost, int registryPort) {
        this.replicaId = replicaId;
        this.peerBindingName = peerBindingName;
        this.registryHost = registryHost;
        this.registryPort = registryPort;
        this.entidades = new HashMap<>();
        this.donantes = new LinkedHashSet<>();
        this.subtotalLocal = 0.0;
    }

    @Override
    public RegistroResult registrarEntidad(EntidadRequest request) throws RemoteException {
        validarRequest(request);

        if (entidades.containsKey(request.getIdEntidad())) {
            return crearResultadoRegistro(false, true, replicaId,
                    "La entidad ya estaba registrada en la réplica " + replicaId + ".",
                    getCargaLocal());
        }

        ReplicaCoordinator peer = obtenerPeerCoordinator();
        if (peer.contieneEntidad(request.getIdEntidad())) {
            String replicaAsignada = peer.obtenerReplicaAsignada(request.getIdEntidad());
            return crearResultadoRegistro(false, true, replicaAsignada,
                    "La entidad ya estaba registrada en la réplica " + replicaAsignada + ".",
                    peer.getCargaLocal());
        }

        ReplicaCoordinator destino = seleccionarReplicaParaAlta(peer);
        if (destino == this) {
            return registrarEntidadInterna(request);
        }
        return destino.registrarEntidadInterna(request);
    }

    @Override
    public synchronized RegistroResult registrarEntidadInterna(EntidadRequest request) throws RemoteException {
        validarRequest(request);

        if (entidades.containsKey(request.getIdEntidad())) {
            return crearResultadoRegistro(false, true, replicaId,
                    "La entidad ya estaba registrada en la réplica " + replicaId + ".",
                    entidades.size());
        }

        EntidadRegistrada entidad = new EntidadRegistrada(request.getIdEntidad(), replicaId);
        entidades.put(entidad.getIdEntidad(), entidad);

        return crearResultadoRegistro(true, false, replicaId,
                "Registro correcto en la réplica " + replicaId + ".",
                entidades.size());
    }

    @Override
    public OperacionResult depositarDonacion(String idEntidad, double cantidad) throws RemoteException {
        validarId(idEntidad);
        validarCantidad(cantidad);

        EntidadRegistrada entidad;
        synchronized (this) {
            entidad = entidades.get(idEntidad);
        }
        if (entidad == null) {
            String replicaAsignada = resolverReplicaAsignada(idEntidad);
            return new OperacionResult(false, replicaAsignada,
                    obtenerSubtotalLocal(),
                    mensajeReplicaIncorrecta(replicaAsignada));
        }

        if (!replicaId.equals(entidad.getReplicaAsignada())) {
            return new OperacionResult(false, entidad.getReplicaAsignada(), obtenerSubtotalLocal(),
                    mensajeReplicaIncorrecta(entidad.getReplicaAsignada()));
        }

        synchronized (this) {
            entidad.registrarDonacion(cantidad);
            subtotalLocal += cantidad;
            donantes.add(idEntidad);
            return new OperacionResult(true, replicaId, subtotalLocal,
                    "Donación registrada en la réplica " + replicaId + ".");
        }
    }

    @Override
    public ConsultaResult consultarTotalDonado(String idEntidad) throws RemoteException {
        validarId(idEntidad);

        EntidadRegistrada entidad;
        synchronized (this) {
            entidad = entidades.get(idEntidad);
        }
        if (entidad == null) {
            String replicaAsignada = resolverReplicaAsignada(idEntidad);
            return new ConsultaResult(false, replicaAsignada, 0.0,
                    mensajeReplicaIncorrecta(replicaAsignada));
        }
        synchronized (this) {
            if (!entidad.hasDepositado()) {
                return new ConsultaResult(false, replicaId, 0.0,
                        "La entidad todavía no ha realizado ningún depósito.");
            }
        }

        double totalLocal = obtenerSubtotalLocal();
        double totalPeer = obtenerPeerCoordinator().obtenerSubtotalLocal();
        return new ConsultaResult(true, replicaId, totalLocal + totalPeer,
                "Consulta consolidada de total donado correcta.");
    }

    @Override
    public ListaDonantesResult listarDonantes(String idEntidad) throws RemoteException {
        validarId(idEntidad);

        EntidadRegistrada entidad;
        synchronized (this) {
            entidad = entidades.get(idEntidad);
        }
        if (entidad == null) {
            String replicaAsignada = resolverReplicaAsignada(idEntidad);
            return new ListaDonantesResult(false, replicaAsignada, List.of(),
                    mensajeReplicaIncorrecta(replicaAsignada));
        }
        synchronized (this) {
            if (!entidad.hasDepositado()) {
                return new ListaDonantesResult(false, replicaId, List.of(),
                        "La entidad todavía no ha realizado ningún depósito.");
            }
        }

        Set<String> consolidado = new LinkedHashSet<>(obtenerDonantesLocales());
        consolidado.addAll(obtenerPeerCoordinator().obtenerDonantesLocales());
        return new ListaDonantesResult(true, replicaId, new ArrayList<>(consolidado),
                "Listado de donantes consolidado correctamente.");
    }

    @Override
    public synchronized boolean contieneEntidad(String idEntidad) throws RemoteException {
        validarId(idEntidad);
        return entidades.containsKey(idEntidad);
    }

    @Override
    public synchronized String obtenerReplicaAsignada(String idEntidad) throws RemoteException {
        validarId(idEntidad);
        EntidadRegistrada entidad = entidades.get(idEntidad);
        return entidad == null ? null : entidad.getReplicaAsignada();
    }

    @Override
    public synchronized int getCargaLocal() {
        return entidades.size();
    }

    @Override
    public synchronized double obtenerSubtotalLocal() {
        return subtotalLocal;
    }

    @Override
    public synchronized List<String> obtenerDonantesLocales() {
        return new ArrayList<>(donantes);
    }

    private ReplicaCoordinator seleccionarReplicaParaAlta(ReplicaCoordinator peer) throws RemoteException {
        int cargaLocal = getCargaLocal();
        int cargaPeer = peer.getCargaLocal();

        if (cargaLocal < cargaPeer) {
            return this;
        }
        if (cargaPeer < cargaLocal) {
            return peer;
        }
        return replicaId.compareTo(peerBindingName) <= 0 ? this : peer;
    }

    private synchronized String obtenerReplicaAsignadaLocal(String idEntidad) {
        EntidadRegistrada entidad = entidades.get(idEntidad);
        return entidad == null ? null : entidad.getReplicaAsignada();
    }

    private String resolverReplicaAsignada(String idEntidad) throws RemoteException {
        String local = obtenerReplicaAsignadaLocal(idEntidad);
        if (local != null) {
            return local;
        }

        ReplicaCoordinator peer = obtenerPeerCoordinator();
        if (peer.contieneEntidad(idEntidad)) {
            return peer.obtenerReplicaAsignada(idEntidad);
        }
        return null;
    }

    private synchronized String mensajeReplicaIncorrecta(String replicaAsignada) {
        if (replicaAsignada == null || replicaAsignada.isEmpty()) {
            return "La entidad no está registrada en ninguna réplica conocida.";
        }
        return "La entidad está asociada a la réplica " + replicaAsignada + ".";
    }

    private ReplicaCoordinator obtenerPeerCoordinator() throws RemoteException {
        if (peerCoordinator != null) {
            return peerCoordinator;
        }

        synchronized (this) {
            if (peerCoordinator != null) {
                return peerCoordinator;
            }

            RemoteException ultimoError = null;
            for (int intento = 1; intento <= 10; intento++) {
                try {
                    peerCoordinator = (ReplicaCoordinator) Naming.lookup(
                            "//" + registryHost + ":" + registryPort + "/" + peerBindingName);
                    return peerCoordinator;
                } catch (Exception e) {
                    ultimoError = new RemoteException("No se pudo localizar la réplica hermana todavía.", e);
                    esperar(300L * intento);
                }
            }
            throw ultimoError;
        }
    }

    private static void esperar(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    private static void validarRequest(EntidadRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La petición de registro no puede ser nula.");
        }
    }

    private static void validarId(String idEntidad) {
        if (idEntidad == null || idEntidad.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador no puede estar vacío.");
        }
    }

    private static void validarCantidad(double cantidad) {
        if (cantidad <= 0.0) {
            throw new IllegalArgumentException("La cantidad donada debe ser positiva.");
        }
    }

    private RegistroResult crearResultadoRegistro(boolean aceptado, boolean yaExistia, String replicaAsignada,
            String mensaje, int cargaReplicaAsignada) {
        return new RegistroResult(aceptado, yaExistia, replicaAsignada, mensaje, cargaReplicaAsignada);
    }
}