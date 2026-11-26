package com.estadistica.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.estadistica.model.Notificacion;
import com.estadistica.repository.NotificacionRepository;

@Service
public class NotificacionService {

    private final NotificacionRepository notificacionRepository;

    public NotificacionService(NotificacionRepository notificacionRepository) {
        this.notificacionRepository = notificacionRepository;
    }

    public void crearNotificacion(
            String usuarioDestinoId,
            String usuarioOrigenId,
            String usuarioOrigenNombre,
            String tipo,
            String mensaje,
            String preguntaId,
            String respuestaId) {

        // No notificar al propio usuario.
        if (usuarioDestinoId == null ||
            usuarioDestinoId.equals(usuarioOrigenId)) {

            return;
        }

        Notificacion notificacion = new Notificacion(
            usuarioDestinoId,
            usuarioOrigenId,
            usuarioOrigenNombre,
            tipo,
            mensaje,
            preguntaId,
            respuestaId
        );

        notificacionRepository.save(notificacion);
    }
    
    public void eliminarPorRespuestaId(String respuestaId) {
        notificacionRepository.deleteByRespuestaId(respuestaId);
    }
    
    public void eliminarPorRespuestas(List<String> respuestaIds) {

        if (respuestaIds == null || respuestaIds.isEmpty()) {
            return;
        }

        notificacionRepository.deleteByRespuestaIdIn(respuestaIds);
    }
    
    public void eliminarPorPreguntaId(String preguntaId) {
        notificacionRepository.deleteByPreguntaId(preguntaId);
    }
}
