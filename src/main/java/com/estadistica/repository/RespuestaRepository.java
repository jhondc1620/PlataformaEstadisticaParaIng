package com.estadistica.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.Respuesta;


public interface RespuestaRepository extends MongoRepository<Respuesta, String> {

    List<Respuesta> findByPreguntaIdOrderByFechaCreacionAsc(String preguntaId);

    List<Respuesta> findByPreguntaIdAndRespuestaPadreIdIsNullOrderByFechaCreacionAsc(String preguntaId);

    List<Respuesta> findByPreguntaIdAndRespuestaPadreIdOrderByFechaCreacionAsc(String preguntaId, String respuestaPadreId);

    long countByPreguntaId(String preguntaId);

    long countByPreguntaIdAndRespuestaPadreId(String preguntaId, String respuestaPadreId);
    
    List<Respuesta> findByAutorId(String autorId);

    List<Respuesta> findByRespuestaPadreId(String respuestaPadreId);

    long countByLikesUsuariosContaining(String usuarioId);
    
    long countByRespuestaPadreId(String respuestaPadreId);
    
    List<Respuesta> findByPreguntaId(String preguntaId);
}
