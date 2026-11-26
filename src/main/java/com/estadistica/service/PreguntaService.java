package com.estadistica.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.estadistica.model.Pregunta;
import com.estadistica.model.Respuesta;
import com.estadistica.model.Usuario;
import com.estadistica.repository.PreguntaRepository;
import com.estadistica.repository.RespuestaRepository;

@Service
public class PreguntaService {

    private final PreguntaRepository preguntaRepository;
    private final RespuestaRepository respuestaRepository;
    private final NotificacionService notificacionService;

    public PreguntaService(
            PreguntaRepository preguntaRepository,
            RespuestaRepository respuestaRepository,
            NotificacionService notificacionService) {

        this.preguntaRepository = preguntaRepository;
        this.respuestaRepository = respuestaRepository;
        this.notificacionService = notificacionService;
    }

    public Pregunta crearPregunta(
            String titulo,
            String contenido,
            String categoria,
            Usuario usuario) {

        validarPregunta(titulo, contenido, categoria);

        Pregunta pregunta = new Pregunta(
            titulo.trim(),
            contenido.trim(),
            categoria,
            usuario.getId(),
            usuario.getNombre(),
            usuario.getRol()
        );

        return preguntaRepository.save(pregunta);
    }

    // EDITAR: solamente el autor.
    public Pregunta editarPregunta(
            String id,
            String titulo,
            String contenido,
            String categoria,
            Usuario usuario) {

        validarPregunta(titulo, contenido, categoria);

        Pregunta pregunta = obtenerPorId(id);

        if (!pregunta.getAutorId().equals(usuario.getId())) {
            throw new IllegalArgumentException(
                "Solo el autor puede editar esta pregunta."
            );
        }

        pregunta.setTitulo(titulo.trim());
        pregunta.setContenido(contenido.trim());
        pregunta.setCategoria(categoria);

        return preguntaRepository.save(pregunta);
    }

    // ELIMINAR: autor o docente.
    public void eliminarPregunta(String id, Usuario usuario) {

        Pregunta pregunta = obtenerPorId(id);

        boolean esAutor =
            pregunta.getAutorId().equals(usuario.getId());

        boolean esDocente = esDocente(usuario);

        if (!esAutor && !esDocente) {
            throw new IllegalArgumentException(
                "No tienes permiso para eliminar esta pregunta."
            );
        }

        // Obtener todas las respuestas de la pregunta.
        List<Respuesta> respuestas =
            respuestaRepository.findByPreguntaId(id);

        // Eliminar las notificaciones relacionadas con la pregunta.
        notificacionService.eliminarPorPreguntaId(id);

        // Eliminar todas las respuestas y sus notificaciones.
        respuestaRepository.deleteAll(respuestas);

        // Eliminar la pregunta.
        preguntaRepository.delete(pregunta);
    }

    // ANCLAR / DESANCLAR: exclusivamente docentes.
    public Pregunta alternarAnclado(
            String id,
            Usuario usuario) {

        verificarDocente(usuario);

        Pregunta pregunta = obtenerPorId(id);

        pregunta.setAnclada(!pregunta.isAnclada());

        return preguntaRepository.save(pregunta);
    }

    // PREGUNTAS ANCLADAS PRIMERO.
    public List<Pregunta> obtenerPreguntas() {

        return preguntaRepository
            .findAllByOrderByFechaCreacionDesc()
            .stream()
            .sorted(
                Comparator.comparing(
                    Pregunta::isAnclada
                ).reversed()
                .thenComparing(
                    Pregunta::getFechaCreacion,
                    Comparator.reverseOrder()
                )
            )
            .toList();
    }

    public List<Pregunta> obtenerPreguntasUsuario(String autorId) {

        return preguntaRepository
            .findByAutorIdOrderByFechaCreacionDesc(autorId);
    }

    public long contarPreguntas() {
        return preguntaRepository.count();
    }

    public Pregunta obtenerPorId(String id) {

        return preguntaRepository.findById(id)
            .orElseThrow(() ->
                new IllegalArgumentException(
                    "La pregunta no existe o fue eliminada."
                )
            );
    }

    private void validarPregunta(
            String titulo,
            String contenido,
            String categoria) {

        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException(
                "El título es obligatorio."
            );
        }

        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException(
                "El contenido es obligatorio."
            );
        }

        if (titulo.trim().length() > 150) {
            throw new IllegalArgumentException(
                "El título no puede superar los 150 caracteres."
            );
        }

        if (contenido.trim().length() > 10000) {
            throw new IllegalArgumentException(
                "El contenido no puede superar los 10000 caracteres."
            );
        }

        if (categoria == null || categoria.isBlank()) {
            throw new IllegalArgumentException(
                "Debes seleccionar una categoría."
            );
        }
    }

    private boolean esDocente(Usuario usuario) {
        return usuario.getRol() != null
            && usuario.getRol().equalsIgnoreCase("DOCENTE");
    }

    private void verificarDocente(Usuario usuario) {

        if (!esDocente(usuario)) {
            throw new IllegalArgumentException(
                "Solo los docentes pueden realizar esta acción."
            );
        }
    }
}
