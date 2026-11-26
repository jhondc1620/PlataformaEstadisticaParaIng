package com.estadistica.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.Pregunta;


public interface PreguntaRepository extends MongoRepository<Pregunta, String> {

    List<Pregunta> findAllByOrderByFechaCreacionDesc();

    List<Pregunta> findByAutorIdOrderByFechaCreacionDesc(String autorId);
}
