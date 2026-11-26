package com.estadistica.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.Notificacion;


public interface NotificacionRepository extends MongoRepository<Notificacion, String> {

    List<Notificacion> findByUsuarioDestinoIdOrderByFechaCreacionDesc(String usuarioDestinoId);

    long countByUsuarioDestinoIdAndLeidaFalse(String usuarioDestinoId);

    List<Notificacion> findByUsuarioDestinoIdAndLeidaFalse(String usuarioDestinoId);
    
    void deleteByRespuestaId(String respuestaId);
    
    void deleteByRespuestaIdIn(List<String> respuestaIds);
    
    void deleteByPreguntaId(String preguntaId);
}
