
package com.estadistica.model;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "grupos")
public class Grupo {

    @Id
    private String id;

    private String codigo;
    private String docenteId;

    private List<String> estudiantesIds = new ArrayList<>();

    // Configuración de los módulos para este grupo
    private List<ConfiguracionModulo> modulos = new ArrayList<>();

    public Grupo() {
        inicializarModulos();
    }

    // Crea los tres módulos inicialmente bloqueados
    public void inicializarModulos() {

        if (modulos == null) {
            modulos = new ArrayList<>();
        }

        for (int numero = 1; numero <= 3; numero++) {

            final int numeroModulo = numero;

            boolean existe = modulos.stream()
                    .anyMatch(m -> m.getNumero() == numeroModulo);

            if (!existe) {
                modulos.add(new ConfiguracionModulo(
                        numeroModulo,
                        false,
                        new ArrayList<>()
                ));
            }
        }
    }

    public ConfiguracionModulo obtenerModulo(int numero) {

        if (modulos == null) {
            inicializarModulos();
        }

        return modulos.stream()
                .filter(m -> m.getNumero() == numero)
                .findFirst()
                .orElse(null);
    }

    public String getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getDocenteId() {
        return docenteId;
    }

    public void setDocenteId(String docenteId) {
        this.docenteId = docenteId;
    }

    public List<String> getEstudiantesIds() {
        return estudiantesIds;
    }

    public void setEstudiantesIds(List<String> estudiantesIds) {
        this.estudiantesIds = estudiantesIds == null
                ? new ArrayList<>()
                : new ArrayList<>(estudiantesIds);
    }

    public List<ConfiguracionModulo> getModulos() {
        return modulos;
    }

    public void setModulos(List<ConfiguracionModulo> modulos) {
        this.modulos = modulos == null
                ? new ArrayList<>()
                : new ArrayList<>(modulos);
    }

    // Clase interna: configuración de cada módulo
    public static class ConfiguracionModulo {

        private int numero;
        private boolean habilitado;
        private List<String> temasHabilitados = new ArrayList<>();

        public ConfiguracionModulo() {
        }

        public ConfiguracionModulo(
                int numero,
                boolean habilitado,
                List<String> temasHabilitados) {

            this.numero = numero;
            this.habilitado = habilitado;
            this.temasHabilitados = temasHabilitados == null
                    ? new ArrayList<>()
                    : new ArrayList<>(temasHabilitados);
        }

        public int getNumero() {
            return numero;
        }

        public void setNumero(int numero) {
            this.numero = numero;
        }

        public boolean isHabilitado() {
            return habilitado;
        }

        public void setHabilitado(boolean habilitado) {
            this.habilitado = habilitado;
        }

        public List<String> getTemasHabilitados() {
            return temasHabilitados;
        }

        public void setTemasHabilitados(List<String> temasHabilitados) {
            this.temasHabilitados = temasHabilitados == null
                    ? new ArrayList<>()
                    : new ArrayList<>(temasHabilitados);
        }
    }
}
