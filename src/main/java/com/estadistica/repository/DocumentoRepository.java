package com.estadistica.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.estadistica.model.Documento;

@Repository
public interface DocumentoRepository extends MongoRepository<Documento, String> {

}
