package com.estadistica.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.estadistica.model.Pregunta;
import com.estadistica.model.Respuesta;
import com.estadistica.model.Usuario;
import com.estadistica.repository.PreguntaRepository;
import com.estadistica.repository.RespuestaRepository;

@Service
public class RespuestaService {

    private final RespuestaRepository respuestaRepository;
    private final PreguntaRepository preguntaRepository;
    private final NotificacionService notificacionService;

    public RespuestaService(RespuestaRepository respuestaRepository, PreguntaRepository preguntaRepository, NotificacionService notificacionService) {
        this.respuestaRepository = respuestaRepository;
        this.preguntaRepository = preguntaRepository;
        this.notificacionService = notificacionService;
    }

    // CREAR RESPUESTA PRINCIPAL
    public Respuesta crearRespuesta(
            String preguntaId,
            String contenido,
            Usuario usuario) {

        Pregunta pregunta = obtenerPregunta(preguntaId);

        validarContenido(contenido);

        Respuesta respuesta = new Respuesta(
            pregunta.getId(),
            null,
            contenido.trim(),
            usuario.getId(),
            usuario.getNombre(),
            usuario.getRol()
        );

        Respuesta guardada = respuestaRepository.save(respuesta);

        actualizarTotalRespuestas(pregunta);

        return guardada;
    }

    // CREAR RESPUESTA ANIDADA
    public Respuesta crearRespuestaAnidada(
            String preguntaId,
            String respuestaPadreId,
            String contenido,
            Usuario usuario) {

        Pregunta pregunta = obtenerPregunta(preguntaId);

        validarContenido(contenido);

        Respuesta respuestaPadre = respuestaRepository
                .findById(respuestaPadreId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "La respuesta a la que intentas responder no existe."
                    )
                );

        if (!preguntaId.equals(respuestaPadre.getPreguntaId())) {
            throw new IllegalArgumentException(
                "La respuesta no pertenece a esta pregunta."
            );
        }

        if (respuestaPadre.getRespuestaPadreId() != null) {
            throw new IllegalArgumentException(
                "Solo puedes responder a respuestas principales."
            );
        }

        Respuesta respuesta = new Respuesta(
            pregunta.getId(),
            respuestaPadre.getId(),
            contenido.trim(),
            usuario.getId(),
            usuario.getNombre(),
            usuario.getRol()
        );

        Respuesta guardada = respuestaRepository.save(respuesta);

        actualizarTotalRespuestasPadre(respuestaPadre);

        actualizarTotalRespuestas(pregunta);

        return guardada;
    }

    // OBTENER RESPUESTAS PRINCIPALES CON SUS HIJAS
    public List<Respuesta> obtenerRespuestas(String preguntaId) {

        List<Respuesta> principales = respuestaRepository
                .findByPreguntaIdAndRespuestaPadreIdIsNullOrderByFechaCreacionAsc(
                    preguntaId
                );

        for (Respuesta respuesta : principales) {

            List<Respuesta> anidadas = respuestaRepository
                    .findByPreguntaIdAndRespuestaPadreIdOrderByFechaCreacionAsc(
                        preguntaId,
                        respuesta.getId()
                    );

            respuesta.setRespuestasAnidadas(anidadas);
            
            anidadas.sort(
            	    java.util.Comparator
            	        .comparing(Respuesta::isAnclada)
            	        .reversed()
            	        .thenComparing(Respuesta::getFechaCreacion)
            	);
            
            respuesta.setTotalRespuestas(anidadas.size());
        }
        
        principales.sort(
        	    java.util.Comparator
        	        .comparing(Respuesta::isAnclada)
        	        .reversed()
        	        .thenComparing(Respuesta::getFechaCreacion)
        	);

        return principales;
    }

    // CONTAR TODAS LAS RESPUESTAS
    public long contarRespuestas(String preguntaId) {
        return respuestaRepository.countByPreguntaId(preguntaId);
    }
    
    // Contar respuestas anidadas de un padre.
    public long contarRespuestasAnidadas(String respuestaPadreId) {
    	return respuestaRepository.countByRespuestaPadreId(respuestaPadreId);
    }

    // ==================================================
    // EDITAR RESPUESTA
    // ==================================================

    public Respuesta editarRespuesta(
            String respuestaId,
            String contenido,
            Usuario usuario) {

        validarContenido(contenido);

        Respuesta respuesta = obtenerRespuesta(respuestaId);

        verificarAutor(respuesta, usuario);

        respuesta.setContenido(contenido.trim());
        respuesta.setFechaEdicion(LocalDateTime.now());

        return respuestaRepository.save(respuesta);
    }

    // ==================================================
    // ELIMINAR RESPUESTA
    // ==================================================

	public void eliminarRespuesta(String respuestaId, Usuario usuario) {
	
	    Respuesta respuesta = obtenerRespuesta(respuestaId);
	
	    boolean esAutor = respuesta.getAutorId().equals(usuario.getId());

	    	boolean esDocente =
	    	    usuario.getRol() != null
	    	    && usuario.getRol().equalsIgnoreCase("DOCENTE");

	    	if (!esAutor && !esDocente) {
	    	    throw new IllegalArgumentException(
	    	        "No tienes permiso para eliminar esta respuesta."
	    	    );
	    	}
	
	    Pregunta pregunta = obtenerPregunta(respuesta.getPreguntaId());
	
	    String respuestaPadreId = respuesta.getRespuestaPadreId();
	
	    // Lista de identificadores cuyas notificaciones se eliminarán.
	    List<String> idsRespuestas = new ArrayList<>();
	
	    idsRespuestas.add(respuestaId);
	
	    // Si es principal, buscar sus respuestas anidadas.
	    List<Respuesta> anidadas = new ArrayList<>();
	
	    if (respuestaPadreId == null) {
	
	        anidadas = respuestaRepository
	                .findByPreguntaIdAndRespuestaPadreIdOrderByFechaCreacionAsc(
	                    respuesta.getPreguntaId(),
	                    respuestaId
	                );
	
	        for (Respuesta anidada : anidadas) {
	            idsRespuestas.add(anidada.getId());
	        }
	
	        // Eliminar todas las respuestas anidadas.
	        respuestaRepository.deleteAll(anidadas);
	    }
	
	    // Eliminar todas las notificaciones relacionadas.
	    notificacionService.eliminarPorRespuestas(idsRespuestas);
	
	    // Eliminar la respuesta principal o anidada.
	    respuestaRepository.delete(respuesta);
	
	    // Actualizar contador del padre.
	    if (respuestaPadreId != null) {
	
	        Respuesta padre = respuestaRepository
	                .findById(respuestaPadreId)
	                .orElse(null);
	
	        if (padre != null) {
	            actualizarTotalRespuestasPadre(padre);
	        }
	    }
	
	    // Actualizar contador general.
	    actualizarTotalRespuestas(pregunta);
	}


    // ==================================================
    // DAR O QUITAR LIKE
    // ==================================================

    public boolean alternarLike(
            String respuestaId,
            String preguntaId,
            Usuario usuario) {

        Respuesta respuesta = obtenerRespuesta(respuestaId);

        // Verificar que pertenece a la pregunta indicada.
        if (!preguntaId.equals(respuesta.getPreguntaId())) {

            throw new IllegalArgumentException(
                "La respuesta no pertenece a esta pregunta."
            );
        }

        List<String> likes = respuesta.getLikesUsuarios();

        if (likes == null) {
            likes = new ArrayList<>();
        }

        boolean tieneLike = likes.contains(usuario.getId());

        if (tieneLike) {

            // Quitar like.
            likes.remove(usuario.getId());

        } else {

            // Agregar like.
            likes.add(usuario.getId());
        }

        respuesta.setLikesUsuarios(likes);

        respuestaRepository.save(respuesta);

        // true = like agregado
        // false = like eliminado
        return !tieneLike;
    }

    // ==================================================
    // MÉTODOS AUXILIARES
    // ==================================================

    private Respuesta obtenerRespuesta(String respuestaId) {

        return respuestaRepository.findById(respuestaId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "La respuesta que buscas no existe."
                    )
                );
    }

    private void verificarAutor(
            Respuesta respuesta,
            Usuario usuario) {

        if (!respuesta.getAutorId().equals(usuario.getId())) {

            throw new IllegalArgumentException(
                "No tienes permiso para modificar esta respuesta."
            );
        }
    }

    private void actualizarTotalRespuestasPadre(
            Respuesta respuestaPadre) {

        respuestaPadre.setTotalRespuestas(
            (int) respuestaRepository
                .countByPreguntaIdAndRespuestaPadreId(
                    respuestaPadre.getPreguntaId(),
                    respuestaPadre.getId()
                )
        );

        respuestaRepository.save(respuestaPadre);
    }

    private void actualizarTotalRespuestas(Pregunta pregunta) {

        pregunta.setTotalRespuestas(
            (int) respuestaRepository.countByPreguntaId(
                pregunta.getId()
            )
        );

        preguntaRepository.save(pregunta);
    }

    private Pregunta obtenerPregunta(String preguntaId) {

        return preguntaRepository.findById(preguntaId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "La pregunta que buscas no existe."
                    )
                );
    }

    private void validarContenido(String contenido) {

        if (contenido == null || contenido.isBlank()) {

            throw new IllegalArgumentException(
                "La respuesta no puede estar vacía."
            );
        }

        if (contenido.trim().length() > 10000) {

            throw new IllegalArgumentException(
                "La respuesta no puede superar los 10000 caracteres."
            );
        }
    }
    
    public String obtenerAutorId(String respuestaId) {

        Respuesta respuesta = obtenerRespuesta(respuestaId);

        return respuesta.getAutorId();
    }
    
    public Respuesta alternarAnclado(String respuestaId, String preguntaId, Usuario usuario) {

        if (usuario.getRol() == null
                || !usuario.getRol().equalsIgnoreCase("DOCENTE")) {

            throw new IllegalArgumentException(
                "Solo los docentes pueden anclar respuestas."
            );
        }

        Respuesta respuesta = obtenerRespuesta(respuestaId);

        if (!preguntaId.equals(respuesta.getPreguntaId())) {
            throw new IllegalArgumentException(
                "La respuesta no pertenece a esta pregunta."
            );
        }

        respuesta.setAnclada(!respuesta.isAnclada());

        return respuestaRepository.save(respuesta);
    }
}
