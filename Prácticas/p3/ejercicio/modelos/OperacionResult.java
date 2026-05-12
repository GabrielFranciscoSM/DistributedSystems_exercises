package modelos;

import java.io.Serializable;

public class OperacionResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private final boolean aceptado;
    private final String replicaAsignada;
    private final double subtotalLocal;
    private final String mensaje;

    public OperacionResult(boolean aceptado, String replicaAsignada, double subtotalLocal, String mensaje) {
        this.aceptado = aceptado;
        this.replicaAsignada = replicaAsignada;
        this.subtotalLocal = subtotalLocal;
        this.mensaje = mensaje;
    }

    public boolean isAceptado() {
        return aceptado;
    }

    public String getReplicaAsignada() {
        return replicaAsignada;
    }

    public double getSubtotalLocal() {
        return subtotalLocal;
    }

    public String getMensaje() {
        return mensaje;
    }
}
