
package com.estadistica.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.Invitacion;

public interface InvitacionRepository
        extends MongoRepository<Invitacion, String> {

    List<Invitacion> findByEstudianteIdAndEstado(
            String estudianteId,
            String estado);

    List<Invitacion> findByGrupoIdAndEstado(
            String grupoId,
            String estado);

    Optional<Invitacion> findFirstByGrupoIdAndEstudianteIdAndEstado(
            String grupoId,
            String estudianteId,
            String estado);
}
