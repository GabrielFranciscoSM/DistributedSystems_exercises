package modelos;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ListaDonantesResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private final boolean aceptado;
    private final String replicaAsignada;
    private final List<String> donantes;
    private final String mensaje;

    public ListaDonantesResult(boolean aceptado, String replicaAsignada, List<String> donantes, String mensaje) {
        this.aceptado = aceptado;
        this.replicaAsignada = replicaAsignada;
        this.donantes = Collections.unmodifiableList(new ArrayList<>(donantes));
        this.mensaje = mensaje;
    }

    public boolean isAceptado() {
        return aceptado;
    }

    public String getReplicaAsignada() {
        return replicaAsignada;
    }

    public List<String> getDonantes() {
        return donantes;
    }

    public String getMensaje() {
        return mensaje;
    }
}
