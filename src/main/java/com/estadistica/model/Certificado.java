
package com.estadistica.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "certificados")
@CompoundIndex(
    name = "certificado_estudiante_grupo_unico",
    def = "{'estudianteId': 1, 'grupoId': 1}",
    unique = true
)
public class Certificado {

    @Id
    private String id;

    private String estudianteId;
    private String estudianteNombre;
    private String estudianteCorreo;

    private String grupoId;
    private String codigoGrupo;

    private String docenteId;
    private String docenteNombre;
    private String docenteCorreo;

    private String nombreCurso = "Estadística para Ingenieros";

    private List<String> modulosCompletados = new ArrayList<>();

    private int porcentajeFinal;

    private LocalDateTime fechaEmision;

    public Certificado() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEstudianteId() {
        return estudianteId;
    }

    public void setEstudianteId(String estudianteId) {
        this.estudianteId = estudianteId;
    }

    public String getEstudianteNombre() {
        return estudianteNombre;
    }

    public void setEstudianteNombre(String estudianteNombre) {
        this.estudianteNombre = estudianteNombre;
    }

    public String getEstudianteCorreo() {
        return estudianteCorreo;
    }

    public void setEstudianteCorreo(String estudianteCorreo) {
        this.estudianteCorreo = estudianteCorreo;
    }

    public String getGrupoId() {
        return grupoId;
    }

    public void setGrupoId(String grupoId) {
        this.grupoId = grupoId;
    }

    public String getCodigoGrupo() {
        return codigoGrupo;
    }

    public void setCodigoGrupo(String codigoGrupo) {
        this.codigoGrupo = codigoGrupo;
    }

    public String getDocenteId() {
        return docenteId;
    }

    public void setDocenteId(String docenteId) {
        this.docenteId = docenteId;
    }

    public String getDocenteNombre() {
        return docenteNombre;
    }

    public void setDocenteNombre(String docenteNombre) {
        this.docenteNombre = docenteNombre;
    }

    public String getDocenteCorreo() {
        return docenteCorreo;
    }

    public void setDocenteCorreo(String docenteCorreo) {
        this.docenteCorreo = docenteCorreo;
    }

    public String getNombreCurso() {
        return nombreCurso;
    }

    public void setNombreCurso(String nombreCurso) {
        this.nombreCurso = nombreCurso;
    }

    public List<String> getModulosCompletados() {
        return modulosCompletados;
    }

    public void setModulosCompletados(List<String> modulosCompletados) {
        this.modulosCompletados = modulosCompletados == null
                ? new ArrayList<>()
                : new ArrayList<>(modulosCompletados);
    }

    public int getPorcentajeFinal() {
        return porcentajeFinal;
    }

    public void setPorcentajeFinal(int porcentajeFinal) {
        this.porcentajeFinal = porcentajeFinal;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }
}
