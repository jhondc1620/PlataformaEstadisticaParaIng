
package com.estadistica.controller;

import com.estadistica.service.CorreoService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CorreoPruebaController {

    private final CorreoService correoService;

    public CorreoPruebaController(CorreoService correoService) {
        this.correoService = correoService;
    }

    @GetMapping("/admin/probar-correo")
    public String probarCorreo(
            @RequestParam String destino,
            Authentication authentication) {

        try {
            correoService.enviarCorreoPrueba(destino);
            return "Correo de prueba enviado correctamente.";

        } catch (Exception e) {
            return "Error enviando correo: " + e.getMessage();
        }
    }
}
