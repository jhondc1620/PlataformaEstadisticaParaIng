package com.estadistica.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.estadistica.model.TokenRecuperacion;

public interface TokenRecuperacionRepository
        extends MongoRepository<TokenRecuperacion, String> {

    Optional<TokenRecuperacion> findByTokenHash(String tokenHash);

    void deleteByCorreo(String correo);
}