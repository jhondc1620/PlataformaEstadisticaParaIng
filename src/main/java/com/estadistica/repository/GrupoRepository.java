
package com.estadistica.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.Grupo;

public interface GrupoRepository extends MongoRepository<Grupo, String> {

    Optional<Grupo> findByDocenteIdAndCodigo(
            String docenteId, String codigo);

    List<Grupo> findByDocenteId(String docenteId);
    
    // Buscar si el estudiante ya pertenece a cualquier grupo
    Optional<Grupo> findFirstByEstudiantesIdsContaining(String estudianteId);

}
