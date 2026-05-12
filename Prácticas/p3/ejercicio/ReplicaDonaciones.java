import java.rmi.Naming;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import modelos.*;

public class ReplicaDonaciones implements DonacionesService {
    private final String replicaId;
    private final String registryHost;
    private final int registryPort;
    private final List<String> peerBindingNames;

    private final Map<String, EntidadRegistrada> entidades;
    private final Set<String> donantes;
    private double subtotalLocal;
    
    private final Map<String, DonacionesService> peers;

    // --- Estado Exclusión Mutua Distribuida ---
    private long relojLogico = 0;
    private boolean enSC = false;
    private boolean solicitandoSC = false;
    private long timestampSolicitud = 0;
    private final List<String> colaRespuestasDiferidas = new ArrayList<>();
    private int respuestasRecibidas = 0;

    public ReplicaDonaciones(String replicaId, String bindingName, String registryHost, int registryPort, List<String> peerBindingNames) {
        this.replicaId = replicaId;
        this.registryHost = registryHost;
        this.registryPort = registryPort;
        this.peerBindingNames = new ArrayList<>(peerBindingNames);
        this.entidades = new HashMap<>();
        this.donantes = new LinkedHashSet<>();
        this.subtotalLocal = 0.0;
        this.peers = new HashMap<>();
    }

    @Override
    public String getReplicaId() throws RemoteException {
        return replicaId;
    }

    // --- Métodos públicos ---


    // Método para registrar una entidad
    // @param request Petición de registro
    // @return Resultado del registro
    @Override
    public RegistroResult registrarEntidad(EntidadRequest request) throws RemoteException {
        // Validamos que la petición no sea nula
        validarRequest(request);

        // Comprobamos si la entidad ya está registrada en esta réplica
        if (entidades.containsKey(request.getIdEntidad())) {
            return crearResultadoRegistro(false, true, replicaId,
                    "La entidad ya estaba registrada en la réplica " + replicaId + ".",
                    getCargaLocal());
        }

        // Comprobamos si la entidad ya estaba registrada en alguna otra réplica
        for (DonacionesService peer : getTodosPeers()) {
            if (peer.contieneEntidad(request.getIdEntidad())) {
                String replicaAsignada = peer.getReplicaId();
                return crearResultadoRegistro(false, true, replicaAsignada,
                        "La entidad ya estaba registrada en la réplica " + replicaAsignada + ".",
                        peer.getCargaLocal());
            }
        }

        // Delegamos el registro a la réplica seleccionada
        DonacionesService destino = seleccionarReplicaParaAlta();
        if (destino == this) {
            return registrarEntidadInterna(request);
        }
        return destino.registrarEntidadInterna(request);
    }

    // Método para seleccionar la réplica con menor carga
    // @return Réplica con menor carga
    private DonacionesService seleccionarReplicaParaAlta() throws RemoteException {
        DonacionesService destino = this;
        int minCarga = getCargaLocal();
        String minId = replicaId;

        // Iteramos sobre todos los peers para encontrar la réplica con menor carga
        for (DonacionesService peer : getTodosPeers()) {
            int cargaPeer = peer.getCargaLocal();
            String peerId = peer.getReplicaId();
            
            // Si la carga es menor, seleccionamos la réplica
            // Si la carga es igual, seleccionamos la réplica con menor id
            if (cargaPeer < minCarga || (cargaPeer == minCarga && peerId.compareTo(minId) < 0)) {
                minCarga = cargaPeer;
                minId = peerId;
                destino = peer;
            }
        }
        
        return destino;
    }

    // Método para resolver la réplica asignada a una entidad
    private String resolverReplicaAsignada(String idEntidad) throws RemoteException {
        // Comprobamos si la entidad está registrada en esta réplica
        if (contieneEntidad(idEntidad)) {
            return replicaId;
        }

        // Iteramos sobre todos los peers para encontrar la réplica con menor carga
        for (DonacionesService peer : getTodosPeers()) {
            if (peer.contieneEntidad(idEntidad)) {
                return peer.getReplicaId();
            }
        }
        return null;
    }

    // Método para registrar una entidad internamente
    // @param request Petición de registro
    // @return Resultado del registro
    @Override
    public synchronized RegistroResult registrarEntidadInterna(EntidadRequest request) throws RemoteException {
        validarRequest(request);

        // Comprobamos si la entidad ya está registrada en esta réplica
        if (entidades.containsKey(request.getIdEntidad())) {
            return crearResultadoRegistro(false, true, replicaId,
                    "La entidad ya estaba registrada en la réplica " + replicaId + ".",
                    entidades.size());
        }

        // Creamos la entidad y la registramos en la réplica
        EntidadRegistrada entidad = new EntidadRegistrada(request.getIdEntidad(), replicaId);
        entidades.put(entidad.getIdEntidad(), entidad);

        // Devolvemos el resultado del registro
        return crearResultadoRegistro(true, false, replicaId,
                "Registro correcto en la réplica " + replicaId + ".",
                entidades.size());
    }


    // Método para depositar una donación
    // @param idEntidad ID de la entidad
    // @param cantidad Cantidad a donar
    // @return Resultado de la operación
    @Override
    public OperacionResult depositarDonacion(String idEntidad, double cantidad) throws RemoteException {
        validarId(idEntidad);
        validarCantidad(cantidad);

        // Comprobamos si la entidad está registrada en esta réplica
        EntidadRegistrada entidad;
        synchronized (this) {
            entidad = entidades.get(idEntidad);
        }
        
        // Si la entidad no está registrada en esta réplica, delegamos la operación a la réplica correspondiente
        if (entidad == null) {
            String replicaAsignada = resolverReplicaAsignada(idEntidad);
            if (replicaAsignada != null && !replicaId.equals(replicaAsignada)) {
                DonacionesService peerDestino = obtenerPeerPorReplicaId(replicaAsignada);
                if (peerDestino != null) {
                    return peerDestino.depositarDonacion(idEntidad, cantidad);
                }
            }
            return new OperacionResult(false, replicaAsignada,
                    obtenerSubtotalLocal(),
                    mensajeReplicaIncorrecta(replicaAsignada));
        }

        // Solicitamos acceso a la sección crítica
        solicitarSeccionCritica();
        try {
            // Accedemos a la sección crítica
            synchronized (this) {
                entidad.registrarDonacion(cantidad);
                subtotalLocal += cantidad;
                donantes.add(idEntidad);
                return new OperacionResult(true, replicaId, subtotalLocal,
                        "Donación registrada en la réplica " + replicaId + ".");
            }
        } finally {
            // Liberamos la sección crítica
            liberarSeccionCritica();
        }
    }

    // Método para consultar el total donado por una entidad
    @Override
    public ConsultaResult consultarTotalDonado(String idEntidad) throws RemoteException {
        validarId(idEntidad);

        // Comprobamos si la entidad está registrada en esta réplica
        EntidadRegistrada entidad;
        synchronized (this) {
            entidad = entidades.get(idEntidad);
        }
        
        // Si la entidad no está registrada en esta réplica, delegamos la operación a la réplica correspondiente
        if (entidad == null) {
            String replicaAsignada = resolverReplicaAsignada(idEntidad);
            if (replicaAsignada != null && !replicaId.equals(replicaAsignada)) {
                DonacionesService peerDestino = obtenerPeerPorReplicaId(replicaAsignada);
                if (peerDestino != null) {
                    return peerDestino.consultarTotalDonado(idEntidad);
                }
            }
            return new ConsultaResult(false, replicaAsignada, 0.0,
                    mensajeReplicaIncorrecta(replicaAsignada));
        }
        
        // Comprobamos si la entidad ha realizado algún depósito
        synchronized (this) {
            if (!entidad.hasDepositado()) {
                return new ConsultaResult(false, replicaId, 0.0,
                        "La entidad todavía no ha realizado ningún depósito.");
            }
        }

        // Solicitamos acceso a la sección crítica
        solicitarSeccionCritica();
        try {
            // Obtenemos el total donado por esta réplica
            double totalLocal = obtenerSubtotalLocal();
            // Sumamos el total donado por todas las réplicas
            for (DonacionesService peer : getTodosPeers()) {
                totalLocal += peer.obtenerSubtotalLocal();
            }
            return new ConsultaResult(true, replicaId, totalLocal,
                    "Consulta consolidada de total donado correcta.");
        } finally {
            liberarSeccionCritica();
        }
    }

    // Método para listar los donantes de una entidad
    @Override
    public ListaDonantesResult listarDonantes(String idEntidad) throws RemoteException {
        validarId(idEntidad);

        // Comprobamos si la entidad está registrada en esta réplica
        EntidadRegistrada entidad;
        synchronized (this) {
            entidad = entidades.get(idEntidad);
        }
        
        // Si la entidad no está registrada en esta réplica, delegamos la operación a la réplica correspondiente
        if (entidad == null) {
            String replicaAsignada = resolverReplicaAsignada(idEntidad);
            if (replicaAsignada != null && !replicaId.equals(replicaAsignada)) {
                DonacionesService peerDestino = obtenerPeerPorReplicaId(replicaAsignada);
                if (peerDestino != null) {
                    return peerDestino.listarDonantes(idEntidad);
                }
            }
            return new ListaDonantesResult(false, replicaAsignada, List.of(),
                    mensajeReplicaIncorrecta(replicaAsignada));
        }

        // Comprobamos si la entidad ha realizado algún depósito
        synchronized (this) {
            if (!entidad.hasDepositado()) {
                return new ListaDonantesResult(false, replicaId, List.of(),
                        "La entidad todavía no ha realizado ningún depósito.");
            }
        }

        // Solicitamos acceso a la sección crítica
        solicitarSeccionCritica();
        try {
            // Obtenemos el listado de donantes de esta réplica
            Set<String> consolidado = new LinkedHashSet<>(obtenerDonantesLocales());
            // Sumamos el listado de donantes de todas las réplicas
            for (DonacionesService peer : getTodosPeers()) {
                consolidado.addAll(peer.obtenerDonantesLocales());
            }
            return new ListaDonantesResult(true, replicaId, new ArrayList<>(consolidado),
                    "Listado de donantes consolidado correctamente.");
        } finally {
            liberarSeccionCritica();
        }
    }

    // Método para comprobar si una entidad está registrada en esta réplica
    @Override
    public synchronized boolean contieneEntidad(String idEntidad) throws RemoteException {
        validarId(idEntidad);
        return entidades.containsKey(idEntidad);
    }

    // Método para obtener la carga local
    @Override
    public synchronized int getCargaLocal() {
        return entidades.size();
    }

    // Método para obtener el subtotal local
    @Override
    public synchronized double obtenerSubtotalLocal() {
        return subtotalLocal;
    }

    // Método para obtener el listado de donantes locales
    @Override
    public synchronized List<String> obtenerDonantesLocales() {
        return new ArrayList<>(donantes);
    }

    // Método para obtener el mensaje de réplica incorrecta
    private String mensajeReplicaIncorrecta(String replicaAsignada) {
        if (replicaAsignada == null || replicaAsignada.isEmpty()) {
            return "La entidad no está registrada en ninguna réplica conocida.";
        }
        return "La entidad está asociada a la réplica " + replicaAsignada + ".";
    }

    // Método para obtener todos los peers  
    private synchronized List<DonacionesService> getTodosPeers() throws RemoteException {
        // Si ya tenemos todos los peers, devolvemos la lista
        if (peers.size() == peerBindingNames.size()) {
            return new ArrayList<>(peers.values());
        }

        // Si no tenemos todos los peers, intentamos obtenerlos
        RemoteException ultimoError = null;

        // Intentamos obtener todos los peers (máximo 10 veces)
        for (int intento = 1; intento <= 10; intento++) {
            boolean todosResueltos = true;
            
            // Iteramos sobre todos los peers
            for (String pb : peerBindingNames) {
                // Si no tenemos el peer, intentamos obtenerlo
                if (!peers.containsKey(pb)) {
                    try {
                        // Obtenemos el stub del peer
                        DonacionesService stub = (DonacionesService) Naming.lookup(
                                "//" + registryHost + ":" + registryPort + "/" + pb);
                        // Guardamos el stub
                        peers.put(pb, stub);
                    } catch (Exception e) {
                        // Si no podemos obtener el peer, guardamos el error
                        ultimoError = new RemoteException("No se pudo localizar la réplica " + pb + " todavía.", e);
                        todosResueltos = false;
                    }
                }
            }

            // Si todos los peers se han obtenido, devolvemos la lista
            if (todosResueltos) {
                return new ArrayList<>(peers.values());
            }
            // Esperamos antes de volver a intentar
            esperar(300L * intento);
        }
        throw ultimoError;
    }

    // Método para obtener un peer por su id
    private DonacionesService obtenerPeerPorReplicaId(String id) throws RemoteException {
        // Iteramos sobre todos los peers
        for (DonacionesService peer : getTodosPeers()) {
            // Si el id coincide, devolvemos el peer
            if (peer.getReplicaId().equals(id)) {
                return peer;
            }
        }
        // Si no encontramos el peer, devolvemos null
        return null;
    }

    // Método para esperar un tiempo determinado
    private static void esperar(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    // --- Métodos de validación ---

    // Método para validar la petición de registro
    private static void validarRequest(EntidadRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La petición de registro no puede ser nula.");
        }
    }

    // Método para validar el identificador
    private static void validarId(String idEntidad) {
        if (idEntidad == null || idEntidad.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador no puede estar vacío.");
        }
    }

    // Método para validar la cantidad
    private static void validarCantidad(double cantidad) {
        if (cantidad <= 0.0) {
            throw new IllegalArgumentException("La cantidad donada debe ser positiva.");
        }
    }

    // --- Métodos de creación de resultados ---

    // Método para crear un resultado de registro
    private RegistroResult crearResultadoRegistro(boolean aceptado, boolean yaExistia, String replicaAsignada,
            String mensaje, int cargaReplicaAsignada) {
        return new RegistroResult(aceptado, yaExistia, replicaAsignada, mensaje, cargaReplicaAsignada);
    }

    // --- Algoritmo de Ricart-Agrawala ---

    // Método para actualizar el reloj lógico
    private synchronized void actualizarReloj(long tiempoRecibido) {
        relojLogico = Math.max(relojLogico, tiempoRecibido) + 1;
    }

    // Método para solicitar acceso a la sección crítica
    private void solicitarSeccionCritica() throws RemoteException {
        long miTimestamp;

        // Actualizamos el reloj lógico y solicitamos acceso a la sección crítica
        synchronized (this) {
            solicitandoSC = true;
            relojLogico++;
            miTimestamp = relojLogico;
            timestampSolicitud = miTimestamp;
            respuestasRecibidas = 0;
            System.out.println("[Ricart-Agrawala] Solicitando CS con T=" + miTimestamp);
        }

        // Enviamos la solicitud a todos los peers
        for (DonacionesService peer : getTodosPeers()) {
            peer.requestCS(miTimestamp, replicaId);
        }

        // Esperamos a recibir respuestas de todos los peers
        synchronized (this) {
            while (respuestasRecibidas < peerBindingNames.size()) {
                try {
                    wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            enSC = true;
            solicitandoSC = false;
            System.out.println("[Ricart-Agrawala] Entrando en CS");
        }
    }

    // Método para liberar la sección crítica
    private void liberarSeccionCritica() throws RemoteException {
        List<String> diferidos;

        // Liberamos la sección crítica y enviamos respuestas diferidas
        synchronized (this) {
            enSC = false;
            System.out.println("[Ricart-Agrawala] Saliendo de CS");
            diferidos = new ArrayList<>(colaRespuestasDiferidas);
            colaRespuestasDiferidas.clear();
        }
        
        // Enviamos respuestas diferidas
        if (!diferidos.isEmpty()) {
            for (String rep : diferidos) {
                System.out.println("[Ricart-Agrawala] Enviando reply diferido a " + rep);
                DonacionesService peer = obtenerPeerPorReplicaId(rep);
                if (peer != null) {
                    peer.replyCS(replicaId);
                }
            }
        }
    }

    // Método para recibir solicitudes de acceso a la sección crítica
    @Override
    public void requestCS(long timestamp, String replicaSolicitante) throws RemoteException {
        boolean diferir = false;

        // Actualizamos el reloj lógico y decidimos si diferir la respuesta
        synchronized (this) {
            actualizarReloj(timestamp);
            
            if (enSC) {
                diferir = true;
            } else if (solicitandoSC) {
                // Desempate: gana el de menor timestamp. En caso de empate, gana el de menor ID
                if ((timestampSolicitud < timestamp) || 
                    (timestampSolicitud == timestamp && replicaId.compareTo(replicaSolicitante) < 0)) {
                    diferir = true;
                }
            }
            
            // Si diferimos la respuesta, la añadimos a la cola de respuestas diferidas
            if (diferir) {
                System.out.println("[Ricart-Agrawala] Difiriendo respuesta a " + replicaSolicitante + " (T_req=" + timestamp + ", T_mio=" + timestampSolicitud + ")");
                colaRespuestasDiferidas.add(replicaSolicitante);
            }
        }
        
        // Si no diferimos la respuesta, la enviamos inmediatamente
        if (!diferir) {
            System.out.println("[Ricart-Agrawala] Enviando reply inmediato a " + replicaSolicitante);
            DonacionesService peer = obtenerPeerPorReplicaId(replicaSolicitante);
            if (peer != null) {
                peer.replyCS(replicaId);
            }
        }
    }

    // Método para recibir respuestas de acceso a la sección crítica
    @Override
    public synchronized void replyCS(String replicaQueResponde) throws RemoteException {
        System.out.println("[Ricart-Agrawala] Recibido reply de " + replicaQueResponde);
        respuestasRecibidas++;
        notifyAll();
    }
}