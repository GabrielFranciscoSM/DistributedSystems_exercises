package modelos;

public class EntidadRegistrada {
    private final String idEntidad;
    private final String replicaAsignada;
    private double totalDonado;

    public EntidadRegistrada(String idEntidad, String replicaAsignada) {
        this.idEntidad = idEntidad;
        this.replicaAsignada = replicaAsignada;
        this.totalDonado = 0.0;
    }

    public String getIdEntidad() {
        return idEntidad;
    }

    public String getReplicaAsignada() {
        return replicaAsignada;
    }

    public boolean hasDepositado() {
        return totalDonado > 0.0;
    }

    public void registrarDonacion(double cantidad) {
        totalDonado += cantidad;
    }
}
