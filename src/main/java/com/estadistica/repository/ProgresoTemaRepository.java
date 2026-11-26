
package com.estadistica.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.ProgresoTema;

public interface ProgresoTemaRepository
        extends MongoRepository<ProgresoTema, String> {

    // Buscar el progreso de un estudiante en un tema y aula específicos
    List<ProgresoTema> findAllByUsuarioIdAndGrupoIdAndTema(
            String usuarioId,
            String grupoId,
            String tema
    );

    // Consultar todo el progreso de un estudiante dentro de un aula
    List<ProgresoTema> findAllByUsuarioIdAndGrupoId(
            String usuarioId,
            String grupoId
    );

    // Métodos antiguos: conservarlos temporalmente para otros usos
    List<ProgresoTema> findAllByUsuarioIdAndTema(
            String usuarioId,
            String tema
    );

    List<ProgresoTema> findAllByUsuarioId(String usuarioId);
}
