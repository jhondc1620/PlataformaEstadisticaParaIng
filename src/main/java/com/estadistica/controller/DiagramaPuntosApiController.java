
package com.estadistica.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.estadistica.dto.AnalisisDiagramaRequest;
import com.estadistica.dto.AnalisisDiagramaResponse;
import com.estadistica.service.DiagramaPuntosService;

@RestController
public class DiagramaPuntosApiController {

    private final DiagramaPuntosService servicio;

    public DiagramaPuntosApiController(
            DiagramaPuntosService servicio) {

        this.servicio = servicio;
    }

    @PostMapping("/api/diagrama-puntos/analizar")
    public AnalisisDiagramaResponse analizar(
            @RequestBody AnalisisDiagramaRequest solicitud) {

        return servicio.analizar(solicitud.datos());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarValidacion(
            IllegalArgumentException ex) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("mensaje", ex.getMessage()));
    }
}
