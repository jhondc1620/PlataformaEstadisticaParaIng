
package com.estadistica.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.ConversacionMario;

public interface ConversacionMarioRepository
        extends MongoRepository<ConversacionMario, String> {

    List<ConversacionMario>
        findByUsuarioCorreoOrderByFechaActualizacionDesc(
            String usuarioCorreo
        );

    Optional<ConversacionMario> findByIdAndUsuarioCorreo(
        String id,
        String usuarioCorreo
    );
}
