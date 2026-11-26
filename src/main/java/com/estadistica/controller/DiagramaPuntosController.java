
package com.estadistica.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DiagramaPuntosController {

    @GetMapping("/modulos/1/diagrama-puntos")
    public String mostrarDiagramaPuntos() {

        return "modulos/modulo1/diagrama-puntos";
    }
}
