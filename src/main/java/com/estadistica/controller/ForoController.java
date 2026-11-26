package com.estadistica.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.estadistica.repository.UsuarioRepository;
import com.estadistica.service.NotificacionService;
import com.estadistica.service.PreguntaService;
import com.estadistica.service.RespuestaService;
import com.estadistica.model.Pregunta;
import com.estadistica.model.Usuario;

@Controller
public class ForoController {

    private final UsuarioRepository userRepository;
    private final PreguntaService preguntaService;
    private final RespuestaService respuestaService;
    private final NotificacionService notificacionService;


    public ForoController(UsuarioRepository userRepository, PreguntaService preguntaService, RespuestaService respuestaService, NotificacionService notificacionService) {
        this.userRepository = userRepository;
        this.preguntaService = preguntaService;
        this.respuestaService = respuestaService;
        this.notificacionService = notificacionService;
    }

    @GetMapping({"/dashboard/foro", "/docente/foro"})
    public String dashboard(Authentication authentication, Model model) {

        Usuario usuario = obtenerUsuarioAutenticado(authentication);

        model.addAttribute("usuario", usuario);
        model.addAttribute("preguntas", preguntaService.obtenerPreguntas());
        model.addAttribute("totalPreguntas", preguntaService.contarPreguntas());

        model.addAttribute(
            "misPreguntas",
            preguntaService.obtenerPreguntasUsuario(usuario.getId()).size()
        );

        String ruta = obtenerRutaBase(usuario);

        return "DOCENTE".equalsIgnoreCase(usuario.getRol())
                ? "docente/foro"
                : "estudiante/foro";
    }

    @PostMapping({"/dashboard/preguntas", "/docente/preguntas"})
    public String publicarPregunta(
            Authentication authentication,
            @RequestParam String titulo,
            @RequestParam String contenido,
            @RequestParam String categoria,
            RedirectAttributes redirectAttributes) {

        try {

            Usuario usuario = obtenerUsuarioAutenticado(authentication);

            preguntaService.crearPregunta(
                titulo,
                contenido,
                categoria,
                usuario
            );

            redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "¡Tu pregunta fue publicada correctamente!"
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                "mensajeError",
                e.getMessage()
            );
        }

        return "redirect:" + obtenerRutaBase(
        	    obtenerUsuarioAutenticado(authentication)
        	) + "/foro";
    }
    
    @GetMapping({"/dashboard/preguntas/{id}", "/docente/preguntas/{id}"})
	public String detallePregunta(
	        @PathVariable String id,
	        Authentication authentication,
	        Model model,
	        RedirectAttributes redirectAttributes) {
	
	    try {
	
	        Usuario usuario = obtenerUsuarioAutenticado(authentication);
	
	        Pregunta pregunta = preguntaService.obtenerPorId(id);
	
	        model.addAttribute("usuario", usuario);
	        model.addAttribute("pregunta", pregunta);
	
	        model.addAttribute(
	            "respuestas",
	            respuestaService.obtenerRespuestas(id)
	        );
	
	        return "DOCENTE".equalsIgnoreCase(usuario.getRol())
	                ? "docente/detalle-pregunta"
	                : "estudiante/detalle-pregunta";
	
	    } catch (IllegalArgumentException e) {
	
	        redirectAttributes.addFlashAttribute(
	            "mensajeError",
	            e.getMessage()
	        );
	
	        return "redirect:" + obtenerRutaBase(
	        	    obtenerUsuarioAutenticado(authentication)
	        	) + "/foro";
	    }
	}
    
    @PostMapping({"/dashboard/preguntas/{id}/respuestas", "/docente/preguntas/{id}/respuestas"})
    @ResponseBody
    public ResponseEntity<Map<String, Object>> publicarRespuesta(
            @PathVariable String id,
            @RequestParam String contenido,
            Authentication authentication) {

        try {

            Usuario usuario = obtenerUsuarioAutenticado(authentication);

            var respuesta = respuestaService.crearRespuesta(
                id,
                contenido,
                usuario
            );
            
            // Obtener el autor de la pregunta.
            Pregunta pregunta = preguntaService.obtenerPorId(id);

            // Crear notificación para el autor.
            notificacionService.crearNotificacion(
                pregunta.getAutorId(),
                usuario.getId(),
                usuario.getNombre(),
                "RESPUESTA_PREGUNTA",
                usuario.getNombre() + " respondió a tu pregunta.",
                id,
                respuesta.getId()
            );

            Map<String, Object> resultado = new HashMap<>();

            resultado.put("success", true);
            resultado.put("id", respuesta.getId());
            resultado.put("contenido", respuesta.getContenido());
            resultado.put("autorId", respuesta.getAutorId());
            resultado.put("autorNombre", respuesta.getAutorNombre());
            resultado.put("autorRol", respuesta.getAutorRol());
            resultado.put("fechaCreacion", respuesta.getFechaCreacion().toString());
            resultado.put("totalLikes", respuesta.getTotalLikes());
            resultado.put("liked", respuesta.tieneLike(usuario.getId()));
            resultado.put("preguntaId", id);
            resultado.put("totalRespuestas", respuestaService.contarRespuestas(id));

            return ResponseEntity.ok(resultado);

        } catch (IllegalArgumentException e) {

            Map<String, Object> resultado = new HashMap<>();

            resultado.put("success", false);
            resultado.put("error", e.getMessage());

            return ResponseEntity.badRequest().body(resultado);
        }
    }
    
    @PostMapping({
        "/dashboard/preguntas/{preguntaId}/respuestas/{respuestaPadreId}/respuestas",
        "/docente/preguntas/{preguntaId}/respuestas/{respuestaPadreId}/respuestas"
    })
    @ResponseBody
	public ResponseEntity<Map<String, Object>> publicarRespuestaAnidada(
	        @PathVariable String preguntaId,
	        @PathVariable String respuestaPadreId,
	        @RequestParam String contenido,
	        Authentication authentication) {

	    try {

	        Usuario usuario = obtenerUsuarioAutenticado(authentication);

	        var respuesta = respuestaService.crearRespuestaAnidada(
	            preguntaId,
	            respuestaPadreId,
	            contenido,
	            usuario
	        );
	        
	        // Obtener el autor de la respuesta original.
	        String autorRespuestaId = respuestaService.obtenerAutorId(respuestaPadreId);

	        // Crear notificación para el autor de esa respuesta.
	        notificacionService.crearNotificacion(
	            autorRespuestaId,
	            usuario.getId(),
	            usuario.getNombre(),
	            "RESPUESTA_RESPUESTA",
	            usuario.getNombre() + " respondió a tu respuesta.",
	            preguntaId,
	            respuesta.getId()
	        );

	        Map<String, Object> resultado = new HashMap<>();

	        resultado.put("success", true);
	        resultado.put("id", respuesta.getId());
	        resultado.put("contenido", respuesta.getContenido());
	        resultado.put("autorNombre", respuesta.getAutorNombre());
	        resultado.put("autorRol", respuesta.getAutorRol());
	        resultado.put("autorId", respuesta.getAutorId());
	        resultado.put("fechaCreacion", respuesta.getFechaCreacion().toString());
	        resultado.put("totalLikes", respuesta.getTotalLikes());
	        resultado.put("liked", respuesta.tieneLike(usuario.getId()));
	        resultado.put("preguntaId", preguntaId);
	        resultado.put("respuestaPadreId", respuestaPadreId);
	        resultado.put("totalRespuestas", respuestaService.contarRespuestas(preguntaId));
	        resultado.put("totalRespuestasPadre", respuesta.getRespuestaPadreId() != null ? 1 : 0);

	        return ResponseEntity.ok(resultado);

	    } catch (IllegalArgumentException e) {

	        Map<String, Object> resultado = new HashMap<>();

	        resultado.put("success", false);
	        resultado.put("error", e.getMessage());

	        return ResponseEntity.badRequest().body(resultado);
	    }
	}

    // ==================================================
    // EDITAR RESPUESTA
    // ==================================================

    @PostMapping({
        "/dashboard/preguntas/{preguntaId}/respuestas/{respuestaId}/editar",
        "/docente/preguntas/{preguntaId}/respuestas/{respuestaId}/editar"
    })
    @ResponseBody
    public ResponseEntity<Map<String, Object>> editarRespuesta(
            @PathVariable String preguntaId,
            @PathVariable String respuestaId,
            @RequestParam String contenido,
            Authentication authentication) {

        try {
            Usuario usuario = obtenerUsuarioAutenticado(authentication);

            // Editar respuesta
            var respuesta = respuestaService.editarRespuesta(
                respuestaId,
                contenido,
                usuario
            );

            Map<String, Object> resultado = new HashMap<>();

            resultado.put("success", true);
            resultado.put("contenido", respuesta.getContenido());
            resultado.put("editada", respuesta.isEditada());

            return ResponseEntity.ok(resultado);

        } catch (IllegalArgumentException e) {

            Map<String, Object> resultado = new HashMap<>();

            resultado.put("success", false);
            resultado.put("error", e.getMessage());

            return ResponseEntity.badRequest().body(resultado);
        }
    }


    // ==================================================
    // ELIMINAR RESPUESTA
    // ==================================================

    @PostMapping({
        "/dashboard/preguntas/{preguntaId}/respuestas/{respuestaId}/eliminar",
        "/docente/preguntas/{preguntaId}/respuestas/{respuestaId}/eliminar"
    })
    public String eliminarRespuesta(
            @PathVariable String preguntaId,
            @PathVariable String respuestaId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            Usuario usuario = obtenerUsuarioAutenticado(authentication);
            respuestaService.eliminarRespuesta(respuestaId, usuario);

            redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "La respuesta fue eliminada correctamente."
            );

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                "mensajeError",
                e.getMessage()
            );
        }

        return "redirect:" + obtenerRutaBase(
        	    obtenerUsuarioAutenticado(authentication)
        	) + "/preguntas/" + preguntaId;
    }


    // ==================================================
    // DAR O QUITAR LIKE
    // ==================================================


    @PostMapping({
        "/dashboard/preguntas/{preguntaId}/respuestas/{respuestaId}/like",
        "/docente/preguntas/{preguntaId}/respuestas/{respuestaId}/like"
    })
	@ResponseBody
	public ResponseEntity<Map<String, Object>> alternarLike(
	        @PathVariable String preguntaId,
	        @PathVariable String respuestaId,
	        Authentication authentication) {
	
	    try {
	
	        Usuario usuario = obtenerUsuarioAutenticado(authentication);
	
	        boolean likeAgregado = respuestaService.alternarLike(
	            respuestaId,
	            preguntaId,
	            usuario
	        );
	
	        Map<String, Object> respuesta = new HashMap<>();
	
	        respuesta.put("success", true);
	        respuesta.put("liked", likeAgregado);
	
	        return ResponseEntity.ok(respuesta);
	
	    } catch (IllegalArgumentException e) {
	
	        Map<String, Object> respuesta = new HashMap<>();
	
	        respuesta.put("success", false);
	        respuesta.put("error", e.getMessage());
	
	        return ResponseEntity.badRequest().body(respuesta);
	    }
	}

    private Usuario obtenerUsuarioAutenticado(
            Authentication authentication) {

        return userRepository.findByCorreo(authentication.getName())
                .orElseThrow(() ->
                    new IllegalStateException(
                        "No se encontró el usuario autenticado."
                    )
                );
    }
    
    private String obtenerRutaBase(Usuario usuario) {

        return "DOCENTE".equalsIgnoreCase(usuario.getRol())
                ? "/docente"
                : "/dashboard";
    }
    
    @PostMapping({"/dashboard/preguntas/{id}/editar", "/docente/preguntas/{id}/editar"})
    @ResponseBody
    public ResponseEntity<Map<String, Object>> editarPregunta(
            @PathVariable String id,
            @RequestParam String titulo,
            @RequestParam String contenido,
            @RequestParam String categoria,
            Authentication authentication) {

        try {
            Usuario usuario = obtenerUsuarioAutenticado(authentication);

            Pregunta pregunta = preguntaService.editarPregunta(
                id, titulo, contenido, categoria, usuario
            );

            return ResponseEntity.ok(Map.of(
                "success", true,
                "titulo", pregunta.getTitulo(),
                "contenido", pregunta.getContenido(),
                "categoria", pregunta.getCategoria()
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }
    
    @PostMapping({"/dashboard/preguntas/{id}/eliminar", "/docente/preguntas/{id}/eliminar"})
    public String eliminarPregunta(
            @PathVariable String id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Usuario usuario = obtenerUsuarioAutenticado(authentication);

        try {
            preguntaService.eliminarPregunta(id, usuario);

            redirectAttributes.addFlashAttribute(
                "mensajeExito",
                "La pregunta fue eliminada correctamente."
            );

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                "mensajeError",
                e.getMessage()
            );
        }

        return "redirect:" + obtenerRutaBase(usuario) + "/foro";
    }
    
    @PostMapping({"/dashboard/preguntas/{id}/anclar", "/docente/preguntas/{id}/anclar"})
    @ResponseBody
    public ResponseEntity<Map<String, Object>> alternarAncladoPregunta(
            @PathVariable String id,
            Authentication authentication) {

        try {
            Usuario usuario = obtenerUsuarioAutenticado(authentication);

            Pregunta pregunta = preguntaService.alternarAnclado(
                id, usuario
            );

            return ResponseEntity.ok(Map.of(
                "success", true,
                "anclada", pregunta.isAnclada()
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }
    
    @PostMapping({
        "/dashboard/preguntas/{preguntaId}/respuestas/{respuestaId}/anclar",
        "/docente/preguntas/{preguntaId}/respuestas/{respuestaId}/anclar"
    })
    @ResponseBody
    public ResponseEntity<Map<String, Object>> alternarAncladoRespuesta(
            @PathVariable String preguntaId,
            @PathVariable String respuestaId,
            Authentication authentication) {

        try {
            Usuario usuario = obtenerUsuarioAutenticado(authentication);

            var respuesta = respuestaService.alternarAnclado(
                respuestaId,
                preguntaId,
                usuario
            );

            return ResponseEntity.ok(Map.of(
                "success", true,
                "anclada", respuesta.isAnclada()
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }
}
