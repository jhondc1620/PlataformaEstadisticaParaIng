
package com.estadistica.model;

import java.time.LocalDateTime;

public class MensajeMario {

    private String rol;
    private String contenido;
    private LocalDateTime fecha;

    public MensajeMario() {
    }

    public MensajeMario(String rol, String contenido) {
        this.rol = rol;
        this.contenido = contenido;
        this.fecha = LocalDateTime.now();
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }
}
