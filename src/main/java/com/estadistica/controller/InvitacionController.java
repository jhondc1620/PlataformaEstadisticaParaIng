
package com.estadistica.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.estadistica.model.Grupo;
import com.estadistica.model.Invitacion;
import com.estadistica.model.Usuario;

import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.InvitacionRepository;
import com.estadistica.repository.UsuarioRepository;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/dashboard/invitaciones")
public class InvitacionController {

    private final InvitacionRepository invitacionRepository;
    private final GrupoRepository grupoRepository;
    private final UsuarioRepository usuarioRepository;

    public InvitacionController(
            InvitacionRepository invitacionRepository,
            GrupoRepository grupoRepository,
            UsuarioRepository usuarioRepository) {

        this.invitacionRepository = invitacionRepository;
        this.grupoRepository = grupoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ==========================================
    // MOSTRAR INVITACIONES RECIBIDAS
    // ==========================================

    @GetMapping
    public String mostrarInvitaciones(
            Authentication authentication,
            Model model) {

        Usuario estudiante = obtenerEstudiante(authentication);

        List<Invitacion> invitaciones =
                invitacionRepository.findByEstudianteIdAndEstado(
                        estudiante.getId(), "PENDIENTE");

        Map<String, Grupo> gruposPorId = new HashMap<>();
        Map<String, Usuario> docentesPorId = new HashMap<>();

        for (Invitacion invitacion : invitaciones) {

            grupoRepository.findById(invitacion.getGrupoId())
                    .ifPresent(grupo ->
                            gruposPorId.put(grupo.getId(), grupo));

            usuarioRepository.findById(invitacion.getDocenteId())
                    .ifPresent(docente ->
                            docentesPorId.put(docente.getId(), docente));
        }

        Optional<Grupo> grupoActual =
                grupoRepository.findFirstByEstudiantesIdsContaining(
                        estudiante.getId());

        model.addAttribute("invitaciones", invitaciones);
        model.addAttribute("gruposPorId", gruposPorId);
        model.addAttribute("docentesPorId", docentesPorId);
        model.addAttribute("grupoActual", grupoActual.orElse(null));

        return "estudiante/mostrarInvitaciones";
    }
    // ==========================================
    // ACEPTAR INVITACIÓN
    // ==========================================

    @PostMapping("/aceptar/{id}")
    public String aceptarInvitacion(
            @PathVariable String id,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario estudiante = obtenerEstudiante(authentication);

        Optional<Invitacion> resultado =
                invitacionRepository.findById(id);

        if (resultado.isEmpty()) {

            redirect.addFlashAttribute(
                    "error", "La invitación no existe.");

            return "redirect:/dashboard/invitaciones";
        }

        Invitacion invitacion = resultado.get();

        // Verificar que la invitación pertenezca al estudiante
        if (!estudiante.getId().equals(invitacion.getEstudianteId())
                || !"PENDIENTE".equals(invitacion.getEstado())) {

            redirect.addFlashAttribute(
                    "error", "No puedes aceptar esta invitación.");

            return "redirect:/dashboard/invitaciones";
        }

        // Buscar el grupo de la invitación
        Optional<Grupo> resultadoGrupo =
                grupoRepository.findById(invitacion.getGrupoId());

        if (resultadoGrupo.isEmpty()) {

            redirect.addFlashAttribute(
                    "error", "El grupo ya no está disponible.");

            return "redirect:/dashboard/invitaciones";
        }

        Grupo grupo = resultadoGrupo.get();

        // Verificar que la invitación corresponda al docente del grupo
        if (!grupo.getDocenteId().equals(invitacion.getDocenteId())) {

            redirect.addFlashAttribute(
                    "error", "La invitación no es válida.");

            return "redirect:/dashboard/invitaciones";
        }

        // ==========================================
        // REGLA: UN ESTUDIANTE SOLO PUEDE ESTAR
        // INSCRITO EN UN GRUPO A LA VEZ
        // ==========================================

        Optional<Grupo> grupoExistente =
                grupoRepository.findFirstByEstudiantesIdsContaining(
                        estudiante.getId());

        if (grupoExistente.isPresent()
                && !grupoExistente.get().getId().equals(grupo.getId())) {

            redirect.addFlashAttribute(
                    "error",
                    "Ya perteneces al grupo "
                    + grupoExistente.get().getCodigo()
                    + ". No puedes pertenecer a dos grupos al mismo tiempo.");

            return "redirect:/dashboard/invitaciones";
        }

        // ==========================================
        // AGREGAR ESTUDIANTE AL GRUPO
        // ==========================================

        if (grupo.getEstudiantesIds() == null) {
            grupo.setEstudiantesIds(new ArrayList<>());
        }

        if (!grupo.getEstudiantesIds().contains(estudiante.getId())) {
            grupo.getEstudiantesIds().add(estudiante.getId());
        }

        grupoRepository.save(grupo);

        // Actualizar estado de la invitación
        invitacion.setEstado("ACEPTADA");
        invitacionRepository.save(invitacion);

        redirect.addFlashAttribute(
                "mensaje",
                "¡Te has unido correctamente al grupo "
                + grupo.getCodigo() + "!");

        return "redirect:/dashboard/invitaciones";
    }

    // ==========================================
    // RECHAZAR INVITACIÓN
    // ==========================================

    @PostMapping("/rechazar/{id}")
    public String rechazarInvitacion(
            @PathVariable String id,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario estudiante = obtenerEstudiante(authentication);

        Optional<Invitacion> resultado =
                invitacionRepository.findById(id);

        if (resultado.isEmpty()) {

            redirect.addFlashAttribute(
                    "error", "La invitación no existe.");

            return "redirect:/dashboard/invitaciones";
        }

        Invitacion invitacion = resultado.get();

        if (!estudiante.getId().equals(invitacion.getEstudianteId())
                || !"PENDIENTE".equals(invitacion.getEstado())) {

            redirect.addFlashAttribute(
                    "error", "No puedes rechazar esta invitación.");

            return "redirect:/dashboard/invitaciones";
        }

        invitacion.setEstado("RECHAZADA");
        invitacionRepository.save(invitacion);

        redirect.addFlashAttribute(
                "mensaje", "Has rechazado la invitación.");

        return "redirect:/dashboard/invitaciones";
    }

    // ==========================================
    // OBTENER ESTUDIANTE AUTENTICADO
    // ==========================================

    private Usuario obtenerEstudiante(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("Usuario no autenticado");
        }

        Usuario estudiante = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Estudiante no encontrado"));

        if (!"ESTUDIANTE".equalsIgnoreCase(estudiante.getRol())) {
            throw new RuntimeException(
                    "Acceso exclusivo para estudiantes");
        }

        return estudiante;
    }
    
}
