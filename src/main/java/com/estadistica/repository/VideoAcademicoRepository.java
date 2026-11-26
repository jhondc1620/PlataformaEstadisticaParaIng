
package com.estadistica.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.VideoAcademico;

public interface VideoAcademicoRepository
        extends MongoRepository<VideoAcademico, String> {

    List<VideoAcademico> findAllByOrderByFechaPublicacionDesc();

    List<VideoAcademico> findAllByDocenteIdOrderByFechaPublicacionDesc(
            String docenteId
    );
}
