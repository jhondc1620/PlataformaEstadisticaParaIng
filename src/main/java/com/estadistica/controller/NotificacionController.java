package com.estadistica.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.estadistica.model.Notificacion;
import com.estadistica.model.Usuario;
import com.estadistica.repository.NotificacionRepository;
import com.estadistica.repository.UsuarioRepository;

@RestController
@RequestMapping({"/dashboard/notificaciones", "/docente/notificaciones"})
public class NotificacionController {

    private final UsuarioRepository userRepository;
    private final NotificacionRepository notificacionRepository;

    public NotificacionController(UsuarioRepository userRepository, NotificacionRepository notificacionRepository) {
        this.userRepository = userRepository;
        this.notificacionRepository = notificacionRepository;
    }

    // CONSULTAR NOTIFICACIONES Y CONTADOR
    @GetMapping
    public ResponseEntity<Map<String, Object>> obtenerNotificaciones(Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);

        var notificaciones =
            notificacionRepository
                .findByUsuarioDestinoIdOrderByFechaCreacionDesc(
                    usuario.getId()
                );

        long pendientes =
            notificacionRepository
                .countByUsuarioDestinoIdAndLeidaFalse(
                    usuario.getId()
                );

        Map<String, Object> resultado = new HashMap<>();

        resultado.put("notificaciones", notificaciones);
        resultado.put("noLeidas", pendientes);

        return ResponseEntity.ok(resultado);
    }

    // MARCAR COMO LEÍDA
    @PostMapping("/{id}/leer")
    public ResponseEntity<Map<String, Object>> marcarLeida(
            @PathVariable String id,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);

        Notificacion notificacion =
            notificacionRepository.findById(id)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "La notificación no existe."
                    )
                );

        // Verificar que pertenece al usuario autenticado.
        if (!notificacion.getUsuarioDestinoId()
                .equals(usuario.getId())) {

            return ResponseEntity.status(403).body(
                Map.of(
                    "success", false,
                    "error", "No tienes permiso para modificarla."
                )
            );
        }

        notificacion.setLeida(true);
        notificacionRepository.save(notificacion);

        return ResponseEntity.ok(
            Map.of("success", true)
        );
    }

    private Usuario obtenerUsuario(Authentication authentication) {

        return userRepository.findByCorreo(authentication.getName())
            .orElseThrow(() ->
                new IllegalStateException(
                    "No se encontró el usuario autenticado."
                )
            );
    }
}
