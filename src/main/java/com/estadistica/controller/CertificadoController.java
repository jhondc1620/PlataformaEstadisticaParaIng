
package com.estadistica.controller;

import com.estadistica.model.Certificado;
import com.estadistica.model.Usuario;
import com.estadistica.repository.UsuarioRepository;
import com.estadistica.service.CertificadoPdfService;
import com.estadistica.service.CertificadoService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CertificadoController {

    private final UsuarioRepository usuarioRepository;
    private final CertificadoService certificadoService;
    private final CertificadoPdfService certificadoPdfService;

    public CertificadoController(
            UsuarioRepository usuarioRepository,
            CertificadoService certificadoService,
            CertificadoPdfService certificadoPdfService) {
        this.usuarioRepository = usuarioRepository;
        this.certificadoService = certificadoService;
        this.certificadoPdfService = certificadoPdfService;
    }

    @GetMapping("/certificados/descargar/{certificadoId}")
    public ResponseEntity<byte[]> descargarCertificado(
            @PathVariable String certificadoId,
            Authentication authentication) throws Exception {

        Usuario estudiante = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("No se encontró al estudiante."));

        // Verifica que el certificado pertenezca al estudiante autenticado.
        // No exige que siga perteneciendo al grupo.
        Certificado certificado =
                certificadoService.obtenerCertificadoEstudiante(
                        certificadoId,
                        estudiante.getId()
                );

        byte[] pdf = certificadoPdfService.generarCertificado(certificado);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"certificado-" +
                                certificado.getId() + ".pdf\""
                )
                .body(pdf);
    }
}
