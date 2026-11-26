
package com.estadistica.model;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "progreso_temas")
@CompoundIndex(
    name = "usuario_grupo_tema_unico",
    def = "{'usuarioId': 1, 'grupoId': 1, 'tema': 1}",
    unique = true
)
public class ProgresoTema {

    @Id
    private String id;

    private String usuarioId;

    // Aula a la que pertenece este progreso
    private String grupoId;

    private String tema;

    private String seccionActiva = "introduccion";

    private List<String> completadas = new ArrayList<>();

    public ProgresoTema() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(String usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getGrupoId() {
        return grupoId;
    }

    public void setGrupoId(String grupoId) {
        this.grupoId = grupoId;
    }

    public String getTema() {
        return tema;
    }

    public void setTema(String tema) {
        this.tema = tema;
    }

    public String getSeccionActiva() {
        return seccionActiva;
    }

    public void setSeccionActiva(String seccionActiva) {
        this.seccionActiva = seccionActiva;
    }

    public List<String> getCompletadas() {
        return completadas;
    }

    public void setCompletadas(List<String> completadas) {
        this.completadas = completadas == null
                ? new ArrayList<>()
                : new ArrayList<>(completadas);
    }
}
