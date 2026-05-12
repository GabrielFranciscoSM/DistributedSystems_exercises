package modelos;

import java.io.Serializable;

public class ConsultaResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private final boolean aceptado;
    private final String replicaAsignada;
    private final double totalDonado;
    private final String mensaje;

    public ConsultaResult(boolean aceptado, String replicaAsignada, double totalDonado, String mensaje) {
        this.aceptado = aceptado;
        this.replicaAsignada = replicaAsignada;
        this.totalDonado = totalDonado;
        this.mensaje = mensaje;
    }

    public boolean isAceptado() {
        return aceptado;
    }

    public String getReplicaAsignada() {
        return replicaAsignada;
    }

    public double getTotalDonado() {
        return totalDonado;
    }

    public String getMensaje() {
        return mensaje;
    }
}
