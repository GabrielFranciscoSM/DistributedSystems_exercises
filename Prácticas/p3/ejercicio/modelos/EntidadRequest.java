package modelos;

import java.io.Serializable;

public class EntidadRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String idEntidad;
    private final String nombre;

    public EntidadRequest(String idEntidad, String nombre) {
        this.idEntidad = validarTexto(idEntidad, "idEntidad");
        this.nombre = validarTexto(nombre, "nombre");
    }

    public String getIdEntidad() {
        return idEntidad;
    }

    public String getNombre() {
        return nombre;
    }

    private static String validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo " + campo + " no puede estar vacio.");
        }
        return valor.trim();
    }
}
