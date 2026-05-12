package modelos;

import java.io.Serializable;

public class RegistroResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private final boolean aceptado;
    private final boolean yaExistia;
    private final String replicaAsignada;
    private final String mensaje;
    private final int cargaReplicaAsignada;

    public RegistroResult(boolean aceptado, boolean yaExistia, String replicaAsignada, String mensaje,
            int cargaReplicaAsignada) {
        this.aceptado = aceptado;
        this.yaExistia = yaExistia;
        this.replicaAsignada = replicaAsignada;
        this.mensaje = mensaje;
        this.cargaReplicaAsignada = cargaReplicaAsignada;
    }

    public boolean isAceptado() {
        return aceptado;
    }

    public boolean isYaExistia() {
        return yaExistia;
    }

    public String getReplicaAsignada() {
        return replicaAsignada;
    }

    public String getMensaje() {
        return mensaje;
    }

    public int getCargaReplicaAsignada() {
        return cargaReplicaAsignada;
    }
}
