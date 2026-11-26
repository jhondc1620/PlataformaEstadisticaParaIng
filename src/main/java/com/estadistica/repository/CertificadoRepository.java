
package com.estadistica.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.Certificado;

public interface CertificadoRepository
        extends MongoRepository<Certificado, String> {

    List<Certificado> findAllByEstudianteIdOrderByFechaEmisionDesc(
            String estudianteId
    );

    Optional<Certificado> findByEstudianteIdAndGrupoId(
            String estudianteId,
            String grupoId
    );
}
