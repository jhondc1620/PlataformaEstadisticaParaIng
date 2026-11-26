
package com.estadistica.controller;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.estadistica.model.Usuario;
import com.estadistica.model.VideoAcademico;
import com.estadistica.repository.UsuarioRepository;
import com.estadistica.repository.VideoAcademicoRepository;

@Controller
public class VideoAcademicoController {

    private final VideoAcademicoRepository videoRepository;
    private final UsuarioRepository usuarioRepository;

    public VideoAcademicoController(
            VideoAcademicoRepository videoRepository,
            UsuarioRepository usuarioRepository) {

        this.videoRepository = videoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // =================================================
    // OBTENER DOCENTE AUTENTICADO
    // =================================================

    private Usuario obtenerDocente(Authentication authentication) {

        if (authentication == null) {
            throw new IllegalStateException("Sesión no válida");
        }

        Usuario usuario = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("Usuario no encontrado"));

        if (!"DOCENTE".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalStateException(
                    "No tienes permisos para esta operación");
        }

        return usuario;
    }

    // =================================================
    // VALIDAR Y EXTRAER ID DE YOUTUBE
    // =================================================

    private Optional<String> extraerVideoId(String enlace) {

        if (enlace == null || enlace.isBlank()) {
            return Optional.empty();
        }

        try {
            URI uri = URI.create(enlace.trim());

            String host = uri.getHost();

            if (host == null) {
                return Optional.empty();
            }

            host = host.toLowerCase();

            String id = null;

            if (host.equals("youtu.be")
                    || host.equals("www.youtu.be")) {

                id = uri.getPath().replace("/", "");

            } else if (host.equals("youtube.com")
                    || host.equals("www.youtube.com")
                    || host.equals("m.youtube.com")
                    || host.equals("youtube-nocookie.com")
                    || host.equals("www.youtube-nocookie.com")) {

                String path = uri.getPath();

                if ("/watch".equals(path)) {
                    String query = uri.getQuery();

                    if (query != null) {
                        for (String parametro : query.split("&")) {
                            String[] partes = parametro.split("=", 2);

                            if (partes.length == 2
                                    && "v".equals(partes[0])) {
                                id = partes[1];
                                break;
                            }
                        }
                    }

                } else if (path != null
                        && (path.startsWith("/embed/")
                        || path.startsWith("/shorts/"))) {

                    id = path.substring(path.lastIndexOf("/") + 1);
                }
            }

            if (id == null
                    || !Pattern.matches("[a-zA-Z0-9_-]{11}", id)) {
                return Optional.empty();
            }

            return Optional.of(id);

        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // =================================================
    // PANEL DEL DOCENTE
    // =================================================

    @GetMapping("/docente/videos")
    public String mostrarVideosDocente(
            Authentication authentication,
            Model model) {

        Usuario docente = obtenerDocente(authentication);

        List<VideoAcademico> videos =
                videoRepository.findAllByDocenteIdOrderByFechaPublicacionDesc(
                        docente.getId());

        model.addAttribute("videos", videos);
        model.addAttribute("correoUsuario", docente.getCorreo());
        model.addAttribute("nombreDocente", docente.getNombre());

        return "docente/videos";
    }

    // =================================================
    // PUBLICAR VIDEO
    // =================================================

    @PostMapping("/docente/videos/guardar")
    public String guardarVideo(
            @RequestParam String titulo,
            @RequestParam String descripcion,
            @RequestParam String url,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<String> videoId = extraerVideoId(url);

        if (titulo == null || titulo.isBlank()
                || descripcion == null || descripcion.isBlank()
                || videoId.isEmpty()) {

            redirect.addFlashAttribute(
                    "error",
                    "Verifica el título, la descripción y el enlace de YouTube.");

            return "redirect:/docente/videos";
        }

        VideoAcademico video = new VideoAcademico();

        video.setTitulo(titulo.trim());
        video.setDescripcion(descripcion.trim());
        video.setUrl(url.trim());
        video.setVideoId(videoId.get());

        video.setDocenteId(docente.getId());
        video.setDocenteNombre(docente.getNombre());
        video.setDocenteCorreo(docente.getCorreo());

        video.setFechaPublicacion(LocalDateTime.now());
        video.setFechaActualizacion(LocalDateTime.now());

        videoRepository.save(video);

        redirect.addFlashAttribute(
                "mensaje",
                "¡Video publicado correctamente!");

        return "redirect:/docente/videos";
    }

    // =================================================
    // ACTUALIZAR VIDEO
    // =================================================

    @PostMapping("/docente/videos/actualizar/{id}")
    public String actualizarVideo(
            @PathVariable String id,
            @RequestParam String titulo,
            @RequestParam String descripcion,
            @RequestParam String url,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<VideoAcademico> resultado =
                videoRepository.findById(id);

        if (resultado.isEmpty()
                || !docente.getId().equals(
                        resultado.get().getDocenteId())) {

            redirect.addFlashAttribute(
                    "error",
                    "No puedes modificar este video.");

            return "redirect:/docente/videos";
        }

        Optional<String> videoId = extraerVideoId(url);

        if (titulo == null || titulo.isBlank()
                || descripcion == null || descripcion.isBlank()
                || videoId.isEmpty()) {

            redirect.addFlashAttribute(
                    "error",
                    "Verifica los datos y el enlace de YouTube.");

            return "redirect:/docente/videos";
        }

        VideoAcademico video = resultado.get();

        video.setTitulo(titulo.trim());
        video.setDescripcion(descripcion.trim());
        video.setUrl(url.trim());
        video.setVideoId(videoId.get());
        video.setFechaActualizacion(LocalDateTime.now());

        videoRepository.save(video);

        redirect.addFlashAttribute(
                "mensaje",
                "Video actualizado correctamente.");

        return "redirect:/docente/videos";
    }

    // =================================================
    // ELIMINAR VIDEO
    // =================================================

    @PostMapping("/docente/videos/eliminar/{id}")
    public String eliminarVideo(
            @PathVariable String id,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<VideoAcademico> resultado =
                videoRepository.findById(id);

        if (resultado.isEmpty()
                || !docente.getId().equals(
                        resultado.get().getDocenteId())) {

            redirect.addFlashAttribute(
                    "error",
                    "No puedes eliminar este video.");

            return "redirect:/docente/videos";
        }

        videoRepository.delete(resultado.get());

        redirect.addFlashAttribute(
                "mensaje",
                "Video eliminado correctamente.");

        return "redirect:/docente/videos";
    }

    // =================================================
    // BIBLIOTECA DEL ESTUDIANTE
    // =================================================

    @GetMapping("/videos")
    public String mostrarVideosEstudiante(
            Authentication authentication,
            Model model) {

        Usuario estudiante = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("Usuario no encontrado"));

        if (!"ESTUDIANTE".equalsIgnoreCase(estudiante.getRol())) {
            throw new IllegalStateException(
                    "No tienes permisos para consultar esta sección");
        }

        List<VideoAcademico> videos =
                videoRepository.findAllByOrderByFechaPublicacionDesc();

        model.addAttribute("videos", videos);
        model.addAttribute("nombreEstudiante", estudiante.getNombre());

        return "estudiante/videos";
    }
}
