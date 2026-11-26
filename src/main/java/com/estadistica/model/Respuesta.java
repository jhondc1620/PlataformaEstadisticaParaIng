package com.estadistica.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "respuestas")
public class Respuesta {

    @Id
    private String id;

    private String preguntaId;
    private String respuestaPadreId;

    private String contenido;

    private String autorId;
    private String autorNombre;
    private String autorRol;

    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaEdicion;

    private int totalRespuestas;

    // Usuarios que han dado like
    private List<String> likesUsuarios = new ArrayList<>();

    @Transient
    private List<Respuesta> respuestasAnidadas = new ArrayList<>();
    
    private boolean anclada = false;

    public Respuesta() {
    }

    public Respuesta(String preguntaId, String respuestaPadreId,
                     String contenido, String autorId,
                     String autorNombre, String autorRol) {

        this.preguntaId = preguntaId;
        this.respuestaPadreId = respuestaPadreId;
        this.contenido = contenido;
        this.autorId = autorId;
        this.autorNombre = autorNombre;
        this.autorRol = autorRol;
        this.fechaCreacion = LocalDateTime.now();
        this.totalRespuestas = 0;
        this.likesUsuarios = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPreguntaId() {
        return preguntaId;
    }

    public void setPreguntaId(String preguntaId) {
        this.preguntaId = preguntaId;
    }

    public String getRespuestaPadreId() {
        return respuestaPadreId;
    }

    public void setRespuestaPadreId(String respuestaPadreId) {
        this.respuestaPadreId = respuestaPadreId;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public String getAutorId() {
        return autorId;
    }

    public void setAutorId(String autorId) {
        this.autorId = autorId;
    }

    public String getAutorNombre() {
        return autorNombre;
    }

    public void setAutorNombre(String autorNombre) {
        this.autorNombre = autorNombre;
    }

    public String getAutorRol() {
        return autorRol;
    }

    public void setAutorRol(String autorRol) {
        this.autorRol = autorRol;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaEdicion() {
        return fechaEdicion;
    }

    public void setFechaEdicion(LocalDateTime fechaEdicion) {
        this.fechaEdicion = fechaEdicion;
    }

    public int getTotalRespuestas() {
        return totalRespuestas;
    }

    public void setTotalRespuestas(int totalRespuestas) {
        this.totalRespuestas = totalRespuestas;
    }

    public List<Respuesta> getRespuestasAnidadas() {
        return respuestasAnidadas;
    }

    public void setRespuestasAnidadas(List<Respuesta> respuestasAnidadas) {
        this.respuestasAnidadas = respuestasAnidadas;
    }

    public List<String> getLikesUsuarios() {
        return likesUsuarios;
    }

    public void setLikesUsuarios(List<String> likesUsuarios) {
        this.likesUsuarios = likesUsuarios;
    }

    // Total de likes
    public int getTotalLikes() {
        return likesUsuarios == null ? 0 : likesUsuarios.size();
    }

    // Comprobar si un usuario ya dio like
    public boolean tieneLike(String usuarioId) {
        return likesUsuarios != null
                && likesUsuarios.contains(usuarioId);
    }

    // Comprobar si la respuesta fue editada
    public boolean isEditada() {
        return fechaEdicion != null;
    }
    
    public boolean isAnclada() {
        return anclada;
    }

    public void setAnclada(boolean anclada) {
        this.anclada = anclada;
    }
}
