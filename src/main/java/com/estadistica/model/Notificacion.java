package com.estadistica.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "notificaciones")
public class Notificacion {

    @Id
    private String id;

    private String usuarioDestinoId;
    private String usuarioOrigenId;
    private String usuarioOrigenNombre;

    private String tipo;
    private String mensaje;

    private String preguntaId;
    private String respuestaId;

    private boolean leida;

    private LocalDateTime fechaCreacion;

    public Notificacion() {
    }

    public Notificacion(
            String usuarioDestinoId,
            String usuarioOrigenId,
            String usuarioOrigenNombre,
            String tipo,
            String mensaje,
            String preguntaId,
            String respuestaId) {

        this.usuarioDestinoId = usuarioDestinoId;
        this.usuarioOrigenId = usuarioOrigenId;
        this.usuarioOrigenNombre = usuarioOrigenNombre;
        this.tipo = tipo;
        this.mensaje = mensaje;
        this.preguntaId = preguntaId;
        this.respuestaId = respuestaId;
        this.leida = false;
        this.fechaCreacion = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getUsuarioDestinoId() {
        return usuarioDestinoId;
    }

    public String getUsuarioOrigenId() {
        return usuarioOrigenId;
    }

    public String getUsuarioOrigenNombre() {
        return usuarioOrigenNombre;
    }

    public String getTipo() {
        return tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public String getPreguntaId() {
        return preguntaId;
    }

    public String getRespuestaId() {
        return respuestaId;
    }

    public boolean isLeida() {
        return leida;
    }

    public void setLeida(boolean leida) {
        this.leida = leida;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }
}
