final class EntidadRegistrada {
    private final String idEntidad;
    private final String replicaAsignada;
    private double totalDonado;

    EntidadRegistrada(String idEntidad, String replicaAsignada) {
        this.idEntidad = idEntidad;
        this.replicaAsignada = replicaAsignada;
        this.totalDonado = 0.0;
    }

    String getIdEntidad() {
        return idEntidad;
    }

    String getReplicaAsignada() {
        return replicaAsignada;
    }

    boolean hasDepositado() {
        return totalDonado > 0.0;
    }

    void registrarDonacion(double cantidad) {
        totalDonado += cantidad;
    }

    double getTotalDonado() {
        return totalDonado;
    }
}