
package com.estadistica.chatbot;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.estadistica.model.ConversacionMario;
import com.estadistica.model.MensajeMario;
import com.estadistica.repository.ConversacionMarioRepository;

@RestController
@RequestMapping("/api/mario")
public class ChatbotController {

    private final ChatbotService service;
    private final ConversacionMarioRepository conversacionRepository;

    public ChatbotController(
            ChatbotService service,
            ConversacionMarioRepository conversacionRepository) {

        this.service = service;
        this.conversacionRepository = conversacionRepository;
    }

    // CREAR UNA CONVERSACIÓN
    @PostMapping("/conversaciones")
    public ResponseEntity<?> crearConversacion(
            Authentication authentication) {

        ConversacionMario conversacion = new ConversacionMario();

        conversacion.setUsuarioCorreo(authentication.getName());
        conversacion.setTitulo("Nueva conversación");
        conversacion.setMensajes(new ArrayList<>());

        conversacionRepository.save(conversacion);

        return ResponseEntity.ok(
                new ConversacionResumen(
                        conversacion.getId(),
                        conversacion.getTitulo()
                )
        );
    }

    // LISTAR LAS CONVERSACIONES DEL ESTUDIANTE
    @GetMapping("/conversaciones")
    public ResponseEntity<List<ConversacionResumen>> listarConversaciones(
            Authentication authentication) {

        List<ConversacionResumen> resultado =
                conversacionRepository
                        .findByUsuarioCorreoOrderByFechaActualizacionDesc(
                                authentication.getName()
                        )
                        .stream()
                        .map(c -> new ConversacionResumen(
                                c.getId(),
                                c.getTitulo()
                        ))
                        .toList();

        return ResponseEntity.ok(resultado);
    }

    // RECUPERAR UNA CONVERSACIÓN
    @GetMapping("/conversaciones/{id}")
    public ResponseEntity<?> obtenerConversacion(
            @PathVariable String id,
            Authentication authentication) {

        return conversacionRepository
                .findByIdAndUsuarioCorreo(id, authentication.getName())
                .map(c -> ResponseEntity.ok(
                        new ConversacionDetalle(
                                c.getId(),
                                c.getTitulo(),
                                c.getMensajes()
                        )
                ))
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    // ENVIAR UN MENSAJE DENTRO DE UNA CONVERSACIÓN
    @PostMapping("/conversaciones/{id}/mensajes")
    public ResponseEntity<?> enviarMensaje(
            @PathVariable String id,
            @RequestBody ChatbotRequest request,
            Authentication authentication) {

        if (request == null || request.mensaje() == null
                || request.mensaje().isBlank()) {

            return ResponseEntity.badRequest()
                    .body(new ChatbotResponse(
                            "Escribe una pregunta para Mario."
                    ));
        }

        ConversacionMario conversacion =
                conversacionRepository
                        .findByIdAndUsuarioCorreo(
                                id,
                                authentication.getName()
                        )
                        .orElse(null);

        if (conversacion == null) {
            return ResponseEntity.notFound().build();
        }

        String pregunta = request.mensaje().trim();

        // Guardar la pregunta del estudiante.
        conversacion.getMensajes().add(
                new MensajeMario("usuario", pregunta)
        );

        // El primer mensaje se utiliza como título.
        if (conversacion.getMensajes().size() == 1) {
            String titulo = pregunta.length() > 55
                    ? pregunta.substring(0, 55) + "..."
                    : pregunta;

            conversacion.setTitulo(titulo);
        }

        conversacionRepository.save(conversacion);

        try {

            // Por ahora utiliza el servicio actual de Groq.
        	String respuesta = service.responderConHistorial(
        	        conversacion.getMensajes()
        	);

            // Guardar la respuesta de Mario.
            conversacion.getMensajes().add(
                    new MensajeMario("mario", respuesta)
            );

            conversacion.setFechaActualizacion(
                    java.time.LocalDateTime.now()
            );

            conversacionRepository.save(conversacion);

            return ResponseEntity.ok(
                    new RespuestaMensaje(
                            conversacion.getId(),
                            respuesta
                    )
            );

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(new ChatbotResponse(
                            "No pude responder en este momento. "
                            + "Tu pregunta quedó guardada. Inténtalo nuevamente."
                    ));
        }
    }

    // RESPUESTAS DE LA API
    public record ConversacionResumen(
            String id,
            String titulo) {
    }

    public record ConversacionDetalle(
            String id,
            String titulo,
            List<MensajeMario> mensajes) {
    }

    public record RespuestaMensaje(
            String conversacionId,
            String respuesta) {
    }
}
