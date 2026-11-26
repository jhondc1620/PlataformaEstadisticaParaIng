
package com.estadistica.controller;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.estadistica.model.Grupo;
import com.estadistica.model.ProgresoTema;
import com.estadistica.model.Usuario;
import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.ProgresoTemaRepository;
import com.estadistica.repository.UsuarioRepository;

@RestController
@RequestMapping("/api/progreso")
public class ProgresoTemaApiController {

    private final ProgresoTemaRepository repositorio;
    private final GrupoRepository grupoRepository;
    private final UsuarioRepository usuarioRepository;

    public ProgresoTemaApiController(
            ProgresoTemaRepository repositorio,
            GrupoRepository grupoRepository,
            UsuarioRepository usuarioRepository) {

        this.repositorio = repositorio;
        this.grupoRepository = grupoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    private Usuario obtenerEstudiante(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        return usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .filter(usuario ->
                        "ESTUDIANTE".equalsIgnoreCase(usuario.getRol()))
                .orElse(null);
    }

    private Grupo obtenerGrupoActual(Usuario estudiante) {

        if (estudiante == null) {
            return null;
        }

        return grupoRepository
                .findFirstByEstudiantesIdsContaining(estudiante.getId())
                .orElse(null);
    }

    private ProgresoTema obtenerProgreso(
            String usuarioId,
            String grupoId,
            String tema) {

        List<ProgresoTema> registros =
                repositorio.findAllByUsuarioIdAndGrupoIdAndTema(
                        usuarioId,
                        grupoId,
                        tema);

        if (registros.isEmpty()) {

            ProgresoTema nuevo = new ProgresoTema();

            nuevo.setUsuarioId(usuarioId);
            nuevo.setGrupoId(grupoId);
            nuevo.setTema(tema);
            nuevo.setSeccionActiva("introduccion");
            nuevo.setCompletadas(new ArrayList<>());

            return repositorio.save(nuevo);
        }

        return registros.get(0);
    }

    @GetMapping("/{tema}")
    public ResponseEntity<?> consultar(
            @PathVariable String tema,
            Authentication authentication) {

        if (!tema.matches("[a-z0-9-]{1,80}")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Tema no válido"));
        }

        Usuario estudiante = obtenerEstudiante(authentication);

        if (estudiante == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("mensaje", "Estudiante no autenticado"));
        }

        Grupo grupo = obtenerGrupoActual(estudiante);

        if (grupo == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("mensaje", "No perteneces actualmente a un aula"));
        }

        ProgresoTema progreso = obtenerProgreso(
                estudiante.getId(),
                grupo.getId(),
                tema);

        return ResponseEntity.ok(Map.of(
                "activa", progreso.getSeccionActiva(),
                "completadas", progreso.getCompletadas()
        ));
    }

    @PutMapping("/{tema}")
    public ResponseEntity<?> guardar(
            @PathVariable String tema,
            @RequestBody Map<String, Object> datos,
            Authentication authentication) {

        if (!tema.matches("[a-z0-9-]{1,80}")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Tema no válido"));
        }

        Usuario estudiante = obtenerEstudiante(authentication);

        if (estudiante == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("mensaje", "Estudiante no autenticado"));
        }

        Grupo grupo = obtenerGrupoActual(estudiante);

        if (grupo == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("mensaje", "No perteneces actualmente a un aula"));
        }

        if (datos == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "No se recibieron datos"));
        }

        Object activaDato = datos.get("activa");
        Object completadasDato = datos.get("completadas");

        if (!(activaDato instanceof String activa)
                || !(completadasDato instanceof List<?> lista)) {

            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Datos de progreso no válidos"));
        }

        if (!activa.matches("[a-z0-9-]{1,80}")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Sección activa no válida"));
        }

        LinkedHashSet<String> secciones = new LinkedHashSet<>();

        for (Object elemento : lista) {

            if (!(elemento instanceof String seccion)
                    || !seccion.matches("[a-z0-9-]{1,80}")) {

                return ResponseEntity.badRequest()
                        .body(Map.of("mensaje", "Sección completada no válida"));
            }

            secciones.add(seccion);
        }

        ProgresoTema progreso = obtenerProgreso(
                estudiante.getId(),
                grupo.getId(),
                tema);

        progreso.setUsuarioId(estudiante.getId());
        progreso.setGrupoId(grupo.getId());
        progreso.setTema(tema);
        progreso.setSeccionActiva(activa);
        progreso.setCompletadas(new ArrayList<>(secciones));

        ProgresoTema guardado = repositorio.save(progreso);

        return ResponseEntity.ok(Map.of(
                "mensaje", "Progreso guardado correctamente",
                "tema", guardado.getTema(),
                "activa", guardado.getSeccionActiva(),
                "completadas", guardado.getCompletadas().size()
        ));
    }
}
