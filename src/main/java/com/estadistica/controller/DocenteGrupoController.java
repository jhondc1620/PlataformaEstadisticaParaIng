
package com.estadistica.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


import com.estadistica.model.Grupo;
import com.estadistica.model.Invitacion;
import com.estadistica.model.ProgresoTema;
import com.estadistica.model.Usuario;

import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.InvitacionRepository;
import com.estadistica.repository.ProgresoTemaRepository;
import com.estadistica.repository.UsuarioRepository;

import com.estadistica.service.CorreoService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/docente/grupos")
public class DocenteGrupoController {

    private static final int SESIONES_POR_TEMA = 10;

    private final GrupoRepository grupoRepository;
    private final InvitacionRepository invitacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final CorreoService correoService;
    private final ProgresoTemaRepository progresoTemaRepository;

    public DocenteGrupoController(
            GrupoRepository grupoRepository,
            InvitacionRepository invitacionRepository,
            UsuarioRepository usuarioRepository,
            CorreoService correoService,
            ProgresoTemaRepository progresoTemaRepository) {

        this.grupoRepository = grupoRepository;
        this.invitacionRepository = invitacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.correoService = correoService;
        this.progresoTemaRepository = progresoTemaRepository;
    }

    // =====================================================
    // MOSTRAR DETALLE DEL GRUPO Y PROGRESO DE ESTUDIANTES
    // =====================================================

    @GetMapping("/{id}")
    public String mostrarGrupo(
            @PathVariable String id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<Grupo> resultado = grupoRepository.findById(id);

        if (resultado.isEmpty()) {
            redirect.addFlashAttribute("error", "El grupo no existe.");
            return "redirect:/docente/dashboard";
        }

        Grupo grupo = resultado.get();

        if (!perteneceAlDocente(docente, grupo)) {
            redirect.addFlashAttribute(
                    "error",
                    "No tienes permiso para acceder a este grupo.");

            return "redirect:/docente/dashboard";
        }

        // Listas de estudiantes
        List<Usuario> estudiantesInscritos = new ArrayList<>();
        List<Usuario> estudiantesDisponibles = new ArrayList<>();

        List<Map<String, Object>> estudiantesEnOtrosGrupos =
                new ArrayList<>();

        List<Map<String, String>> invitacionesPendientes =
                new ArrayList<>();

        if (grupo.getEstudiantesIds() == null) {
            grupo.setEstudiantesIds(new ArrayList<>());
        }

        // Obtener estudiantes registrados
        List<Usuario> todosLosEstudiantes =
                usuarioRepository.findByRolIgnoreCase("ESTUDIANTE");

        // Obtener invitaciones pendientes del grupo
        List<Invitacion> pendientesGrupo =
                invitacionRepository.findByGrupoIdAndEstado(
                        grupo.getId(), "PENDIENTE");

        Set<String> estudiantesConInvitacionPendiente =
                new HashSet<>();

        for (Invitacion invitacion : pendientesGrupo) {

            estudiantesConInvitacionPendiente.add(
                    invitacion.getEstudianteId());

            Optional<Usuario> estudiante =
                    usuarioRepository.findById(
                            invitacion.getEstudianteId());

            if (estudiante.isPresent()) {

                Map<String, String> datos = new HashMap<>();

                datos.put(
                        "nombreEstudiante",
                        estudiante.get().getNombre());

                datos.put(
                        "correoEstudiante",
                        estudiante.get().getCorreo());

                invitacionesPendientes.add(datos);
            }
        }

        // Clasificar estudiantes
        for (Usuario estudiante : todosLosEstudiantes) {

            // Caso 1: pertenece al grupo actual
            if (grupo.getEstudiantesIds().contains(estudiante.getId())) {

                estudiantesInscritos.add(estudiante);
                continue;
            }

            // Caso 2: invitación pendiente para este grupo
            if (estudiantesConInvitacionPendiente.contains(
                    estudiante.getId())) {
                continue;
            }

            // Caso 3: pertenece a otro grupo
            Optional<Grupo> grupoExistente =
                    grupoRepository.findFirstByEstudiantesIdsContaining(
                            estudiante.getId());

            if (grupoExistente.isPresent()) {

                Grupo otroGrupo = grupoExistente.get();

                Map<String, Object> datos = new HashMap<>();

                datos.put("estudiante", estudiante);
                datos.put("codigoGrupo", otroGrupo.getCodigo());

                estudiantesEnOtrosGrupos.add(datos);
                continue;
            }

            // Caso 4: invitación pendiente en otro grupo
            List<Invitacion> invitacionesDelEstudiante =
                    invitacionRepository.findByEstudianteIdAndEstado(
                            estudiante.getId(), "PENDIENTE");

            boolean tieneOtraInvitacion = false;

            for (Invitacion invitacion : invitacionesDelEstudiante) {

                if (!invitacion.getGrupoId().equals(grupo.getId())) {
                    tieneOtraInvitacion = true;
                    break;
                }
            }

            if (tieneOtraInvitacion) {
                continue;
            }

            // Caso 5: estudiante disponible
            estudiantesDisponibles.add(estudiante);
        }

        // =====================================================
        // CALCULAR PROGRESO DE CADA ESTUDIANTE
        // =====================================================


     // Consultar únicamente el progreso del estudiante
     // dentro del grupo que está visualizando el docente.

     List<Map<String, Object>> estudiantesConProgreso =
             new ArrayList<>();

     int sumaProgresoGrupo = 0;
     int cantidadEstudiantes = 0;
     int estudiantesCompletados = 0;

     for (Usuario estudiante : estudiantesInscritos) {

         // Consultar únicamente los registros del estudiante
         // pertenecientes a este grupo.
         List<ProgresoTema> registros =
                 progresoTemaRepository.findAllByUsuarioIdAndGrupoId(
                         estudiante.getId(),
                         grupo.getId()
                 );

         // Unificar las secciones completadas por temática
         Map<String, Set<String>> progresoPorTema =
                 new HashMap<>();

         for (ProgresoTema registro : registros) {

             if (registro.getTema() == null) {
                 continue;
             }

             progresoPorTema.computeIfAbsent(
                     registro.getTema(),
                     k -> new HashSet<>()
             );

             if (registro.getCompletadas() != null) {
                 progresoPorTema.get(registro.getTema())
                         .addAll(registro.getCompletadas());
             }
         }

         Map<String, Object> datosEstudiante =
                 new LinkedHashMap<>();

         datosEstudiante.put("id", estudiante.getId());
         datosEstudiante.put("nombre", estudiante.getNombre());
         datosEstudiante.put("correo", estudiante.getCorreo());

         int sesionesCompletadasGeneral = 0;
         int sesionesDisponiblesGeneral = 0;

         // Calcular progreso de los tres módulos
         for (int numeroModulo = 1;
                 numeroModulo <= 3;
                 numeroModulo++) {

             Grupo.ConfiguracionModulo configuracion =
                     grupo.obtenerModulo(numeroModulo);

             boolean moduloHabilitado =
                     configuracion != null
                     && configuracion.isHabilitado();

             List<String> temasHabilitados =
                     configuracion != null
                     && configuracion.getTemasHabilitados() != null
                             ? configuracion.getTemasHabilitados()
                             : new ArrayList<>();

             int sesionesCompletadasModulo = 0;
             int sesionesDisponiblesModulo = 0;

             if (moduloHabilitado) {

                 List<Map<String, String>> temas =
                         construirTemasPorModulo().getOrDefault(
                                 numeroModulo,
                                 new ArrayList<>()
                         );

                 for (Map<String, String> tema : temas) {

                     String idTema = tema.get("id");
                     String idProgreso = tema.get("progresoId");

                     // Solo cuentan las temáticas habilitadas
                     if (!temasHabilitados.contains(idTema)) {
                         continue;
                     }

                     sesionesDisponiblesModulo += SESIONES_POR_TEMA;

                     Set<String> completadas =
                             progresoPorTema.getOrDefault(
                                     idProgreso,
                                     new HashSet<>()
                             );

                     int cantidadCompletadas = Math.min(
                             completadas.size(),
                             SESIONES_POR_TEMA
                     );

                     sesionesCompletadasModulo += cantidadCompletadas;
                 }
             }

             int porcentajeModulo = 0;

             if (sesionesDisponiblesModulo > 0) {
                 porcentajeModulo = Math.round(
                         sesionesCompletadasModulo * 100.0f
                                 / sesionesDisponiblesModulo
                 );
             }

             datosEstudiante.put(
                     "progresoModulo" + numeroModulo,
                     porcentajeModulo
             );

             datosEstudiante.put(
                     "sesionesModulo" + numeroModulo,
                     sesionesCompletadasModulo
             );

             datosEstudiante.put(
                     "totalModulo" + numeroModulo,
                     sesionesDisponiblesModulo
             );

             sesionesCompletadasGeneral += sesionesCompletadasModulo;
             sesionesDisponiblesGeneral += sesionesDisponiblesModulo;
         }

         // Calcular progreso general del estudiante
         int progresoGeneral = 0;

         if (sesionesDisponiblesGeneral > 0) {
             progresoGeneral = Math.round(
                     sesionesCompletadasGeneral * 100.0f
                             / sesionesDisponiblesGeneral
             );
         }

         datosEstudiante.put("progresoGeneral", progresoGeneral);
         datosEstudiante.put("sesionesCompletadas", sesionesCompletadasGeneral);
         datosEstudiante.put("sesionesDisponibles", sesionesDisponiblesGeneral);

         estudiantesConProgreso.add(datosEstudiante);

         sumaProgresoGrupo += progresoGeneral;
         cantidadEstudiantes++;

         if (progresoGeneral == 100) {
             estudiantesCompletados++;
         }
     }

        // =====================================================
        // ESTADÍSTICAS GENERALES DEL GRUPO
        // =====================================================

        int promedioProgresoGrupo = 0;

        if (cantidadEstudiantes > 0) {

            promedioProgresoGrupo = Math.round(
                    sumaProgresoGrupo * 1.0f
                            / cantidadEstudiantes);
        }

        int estudiantesPendientes =
                cantidadEstudiantes - estudiantesCompletados;

        // =====================================================
        // ENVIAR INFORMACIÓN A THYMELEAF
        // =====================================================

        model.addAttribute("grupo", grupo);

        model.addAttribute("estudiantes", estudiantesInscritos);

        model.addAttribute(
                "estudiantesDisponibles",
                estudiantesDisponibles);

        model.addAttribute(
                "estudiantesEnOtrosGrupos",
                estudiantesEnOtrosGrupos);

        model.addAttribute(
                "invitacionesPendientes",
                invitacionesPendientes);

        model.addAttribute(
                "temasPorModulo",
                construirTemasPorModulo());

        // Datos de progreso individual
        model.addAttribute(
                "estudiantesConProgreso",
                estudiantesConProgreso);

        // Estadísticas del grupo
        model.addAttribute(
                "promedioProgresoGrupo",
                promedioProgresoGrupo);

        model.addAttribute(
                "estudiantesCompletados",
                estudiantesCompletados);

        model.addAttribute(
                "estudiantesPendientes",
                estudiantesPendientes);

        model.addAttribute(
                "totalEstudiantes",
                cantidadEstudiantes);

        return "docente/grupo-detalle";
    }

    // =====================================================
    // ENVIAR INVITACIÓN
    // =====================================================

    @PostMapping("/{id}/invitar/{estudianteId}")
    public String invitarEstudiante(
            @PathVariable String id,
            @PathVariable String estudianteId,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<Grupo> resultadoGrupo =
                grupoRepository.findById(id);

        if (resultadoGrupo.isEmpty()) {

            redirect.addFlashAttribute(
                    "error", "El grupo no existe.");

            return "redirect:/docente/dashboard";
        }

        Grupo grupo = resultadoGrupo.get();

        if (!perteneceAlDocente(docente, grupo)) {

            redirect.addFlashAttribute(
                    "error",
                    "No tienes permiso para gestionar este grupo.");

            return "redirect:/docente/dashboard";
        }

        Optional<Usuario> resultadoEstudiante =
                usuarioRepository.findById(estudianteId);

        if (resultadoEstudiante.isEmpty()
                || !"ESTUDIANTE".equalsIgnoreCase(
                        resultadoEstudiante.get().getRol())) {

            redirect.addFlashAttribute(
                    "error",
                    "El estudiante seleccionado no existe.");

            return "redirect:/docente/grupos/" + id;
        }

        Usuario estudiante = resultadoEstudiante.get();

        // Comprobar si ya pertenece a algún grupo
        Optional<Grupo> grupoExistente =
                grupoRepository.findFirstByEstudiantesIdsContaining(
                        estudiante.getId());

        if (grupoExistente.isPresent()) {

            redirect.addFlashAttribute(
                    "error",
                    "El estudiante ya pertenece al grupo "
                    + grupoExistente.get().getCodigo() + ".");

            return "redirect:/docente/grupos/" + id;
        }

        // Comprobar invitaciones pendientes
        List<Invitacion> invitacionesPendientes =
                invitacionRepository.findByEstudianteIdAndEstado(
                        estudiante.getId(), "PENDIENTE");

        for (Invitacion pendiente : invitacionesPendientes) {

            if (pendiente.getGrupoId().equals(grupo.getId())) {

                redirect.addFlashAttribute(
                        "error",
                        "Este estudiante ya tiene una invitación pendiente "
                        + "para este grupo.");

                return "redirect:/docente/grupos/" + id;
            }

            Optional<Grupo> otroGrupo =
                    grupoRepository.findById(pendiente.getGrupoId());

            if (otroGrupo.isPresent()) {

                redirect.addFlashAttribute(
                        "error",
                        "El estudiante ya tiene una invitación pendiente "
                        + "para el grupo "
                        + otroGrupo.get().getCodigo() + ".");

                return "redirect:/docente/grupos/" + id;
            }
        }

        // Crear invitación
        Invitacion invitacion = new Invitacion();

        invitacion.setGrupoId(grupo.getId());
        invitacion.setDocenteId(docente.getId());
        invitacion.setEstudianteId(estudiante.getId());
        invitacion.setEstado("PENDIENTE");

        invitacionRepository.save(invitacion);

        // Enviar correo
        try {

            correoService.enviarInvitacion(
                    estudiante.getCorreo(),
                    estudiante.getNombre(),
                    docente.getNombre(),
                    grupo.getCodigo());

            redirect.addFlashAttribute(
                    "mensaje",
                    "Invitación enviada correctamente a "
                    + estudiante.getNombre() + ".");

        } catch (Exception e) {

            redirect.addFlashAttribute(
                    "error",
                    "La invitación quedó registrada, pero no se pudo "
                    + "enviar el correo. El estudiante podrá verla "
                    + "desde su plataforma.");

            System.err.println(
                    "Error enviando invitación: " + e.getMessage());
        }

        return "redirect:/docente/grupos/" + id;
    }

    // =====================================================
    // RETIRAR ESTUDIANTE DEL GRUPO
    // =====================================================

    @PostMapping("/{id}/estudiantes/{estudianteId}/eliminar")
    public String retirarEstudiante(
            @PathVariable String id,
            @PathVariable String estudianteId,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<Grupo> resultadoGrupo =
                grupoRepository.findById(id);

        if (resultadoGrupo.isEmpty()) {

            redirect.addFlashAttribute(
                    "error", "El grupo no existe.");

            return "redirect:/docente/dashboard";
        }

        Grupo grupo = resultadoGrupo.get();

        if (!perteneceAlDocente(docente, grupo)) {

            redirect.addFlashAttribute(
                    "error",
                    "No tienes permiso para modificar este grupo.");

            return "redirect:/docente/dashboard";
        }

        if (grupo.getEstudiantesIds() == null
                || !grupo.getEstudiantesIds().contains(estudianteId)) {

            redirect.addFlashAttribute(
                    "error",
                    "El estudiante no pertenece a este grupo.");

            return "redirect:/docente/grupos/" + id;
        }

        // Retirar al estudiante del grupo
        grupo.getEstudiantesIds().remove(estudianteId);

        grupoRepository.save(grupo);

        // Cambiar invitaciones aceptadas a RETIRADA
        List<Invitacion> invitacionesAceptadas =
                invitacionRepository.findByGrupoIdAndEstado(
                        grupo.getId(), "ACEPTADA");

        for (Invitacion invitacion : invitacionesAceptadas) {

            if (estudianteId.equals(invitacion.getEstudianteId())) {

                invitacion.setEstado("RETIRADA");
                invitacionRepository.save(invitacion);
            }
        }

        redirect.addFlashAttribute(
                "mensaje",
                "El estudiante fue retirado correctamente del grupo "
                + grupo.getCodigo() + ".");

        return "redirect:/docente/grupos/" + id;
    }

    // =====================================================
    // BLOQUEAR / DESBLOQUEAR MÓDULOS
    // =====================================================

    @PostMapping("/{id}/modulos/{numero}/estado")
    public String cambiarEstadoModulo(
            @PathVariable String id,
            @PathVariable int numero,
            @RequestParam boolean habilitado,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<Grupo> resultado =
                grupoRepository.findById(id);

        if (resultado.isEmpty()) {

            redirect.addFlashAttribute(
                    "error", "El grupo no existe.");

            return "redirect:/docente/dashboard";
        }

        Grupo grupo = resultado.get();

        if (!perteneceAlDocente(docente, grupo)) {

            redirect.addFlashAttribute(
                    "error",
                    "No tienes permiso para modificar este grupo.");

            return "redirect:/docente/dashboard";
        }

        if (numero < 1 || numero > 3) {

            redirect.addFlashAttribute(
                    "error", "El módulo seleccionado no es válido.");

            return "redirect:/docente/grupos/" + id;
        }

        grupo.inicializarModulos();

        Grupo.ConfiguracionModulo modulo =
                grupo.obtenerModulo(numero);

        if (modulo == null) {

            redirect.addFlashAttribute(
                    "error",
                    "No se encontró la configuración del módulo.");

            return "redirect:/docente/grupos/" + id;
        }

        modulo.setHabilitado(habilitado);

        grupoRepository.save(grupo);

        redirect.addFlashAttribute(
                "mensaje",
                habilitado
                        ? "Módulo " + numero
                                + " desbloqueado correctamente."
                        : "Módulo " + numero
                                + " bloqueado correctamente.");

        return "redirect:/docente/grupos/" + id;
    }

    // =====================================================
    // HABILITAR / BLOQUEAR TEMAS INDIVIDUALES
    // =====================================================

    @PostMapping("/{id}/modulos/{numero}/temas/{temaId}/estado")
    public String cambiarEstadoTema(
            @PathVariable String id,
            @PathVariable int numero,
            @PathVariable String temaId,
            @RequestParam boolean habilitado,
            Authentication authentication,
            RedirectAttributes redirect) {

        Usuario docente = obtenerDocente(authentication);

        Optional<Grupo> resultado =
                grupoRepository.findById(id);

        if (resultado.isEmpty()) {

            redirect.addFlashAttribute(
                    "error", "El grupo no existe.");

            return "redirect:/docente/dashboard";
        }

        Grupo grupo = resultado.get();

        if (!perteneceAlDocente(docente, grupo)) {

            redirect.addFlashAttribute(
                    "error",
                    "No tienes permiso para modificar este grupo.");

            return "redirect:/docente/dashboard";
        }

        if (numero < 1 || numero > 3) {

            redirect.addFlashAttribute(
                    "error", "Módulo no válido.");

            return "redirect:/docente/grupos/" + id;
        }

        Set<String> temasPermitidos = switch (numero) {

            case 1 -> Set.of(
                    "diagrama-puntos",
                    "tallos-hojas",
                    "histograma"
            );

            case 2 -> Set.of(
                    "media",
                    "moda",
                    "mediana",
                    "media-geometrica",
                    "cuartiles",
                    "percentiles",
                    "varianza",
                    "desviacion-estandar",
                    "coeficiente-variacion",
                    "boxplot"
            );

            case 3 -> Set.of(
                    "combinaciones",
                    "permutaciones",
                    "variaciones",
                    "regla-suma",
                    "regla-producto",
                    "regla-laplace",
                    "teoria-conjuntos"
            );

            default -> Set.of();
        };

        if (!temasPermitidos.contains(temaId)) {

            redirect.addFlashAttribute(
                    "error",
                    "La temática seleccionada no es válida.");

            return "redirect:/docente/grupos/" + id;
        }

        grupo.inicializarModulos();

        Grupo.ConfiguracionModulo modulo =
                grupo.obtenerModulo(numero);

        if (modulo == null) {

            redirect.addFlashAttribute(
                    "error", "No se encontró el módulo.");

            return "redirect:/docente/grupos/" + id;
        }

        if (modulo.getTemasHabilitados() == null) {
            modulo.setTemasHabilitados(new ArrayList<>());
        }

        if (habilitado) {

            if (!modulo.getTemasHabilitados().contains(temaId)) {
                modulo.getTemasHabilitados().add(temaId);
            }

        } else {

            modulo.getTemasHabilitados().remove(temaId);
        }

        grupoRepository.save(grupo);

        redirect.addFlashAttribute(
                "mensaje",
                habilitado
                        ? "Tema habilitado correctamente."
                        : "Tema bloqueado correctamente.");

        return "redirect:/docente/grupos/" + id;
    }

    // =====================================================
    // CATÁLOGO DE TEMAS Y SUS IDENTIFICADORES DE PROGRESO
    // =====================================================

    private Map<Integer, List<Map<String, String>>>
            construirTemasPorModulo() {

        Map<Integer, List<Map<String, String>>> temas =
                new HashMap<>();

        // MÓDULO 1
        temas.put(1, List.of(
                crearTema(
                        "diagrama-puntos",
                        "diagrama-puntos",
                        "Diagrama de puntos"),

                crearTema(
                        "tallos-hojas",
                        "diagrama-tallos-hojas",
                        "Diagrama de tallos y hojas"),

                crearTema(
                        "histograma",
                        "histograma",
                        "Histograma")
        ));

        // MÓDULO 2
        temas.put(2, List.of(
                crearTema(
                        "media",
                        "media-aritmetica",
                        "Media aritmética"),

                crearTema(
                        "moda",
                        "moda",
                        "Moda"),

                crearTema(
                        "mediana",
                        "mediana",
                        "Mediana"),

                crearTema(
                        "media-geometrica",
                        "media-geometrica",
                        "Media geométrica"),

                crearTema(
                        "cuartiles",
                        "cuartiles",
                        "Cuartiles"),

                crearTema(
                        "percentiles",
                        "percentiles",
                        "Percentiles"),

                crearTema(
                        "varianza",
                        "varianza",
                        "Varianza"),

                crearTema(
                        "desviacion-estandar",
                        "desviacion-estandar",
                        "Desviación estándar"),

                crearTema(
                        "coeficiente-variacion",
                        "coeficiente-variacion",
                        "Coeficiente de variación"),

                crearTema(
                        "boxplot",
                        "boxplot",
                        "Diagrama de caja y bigotes")
        ));

        // MÓDULO 3
        temas.put(3, List.of(
                crearTema(
                        "combinaciones",
                        "combinaciones",
                        "Combinaciones"),

                crearTema(
                        "permutaciones",
                        "permutaciones",
                        "Permutaciones"),

                crearTema(
                        "variaciones",
                        "variaciones",
                        "Variaciones"),

                crearTema(
                        "regla-suma",
                        "regla-suma",
                        "Regla de la suma"),

                crearTema(
                        "regla-producto",
                        "regla-producto",
                        "Regla del producto"),

                crearTema(
                        "regla-laplace",
                        "regla-laplace",
                        "Regla de Laplace"),

                crearTema(
                        "teoria-conjuntos",
                        "teoria-conjuntos",
                        "Teoría de conjuntos")
        ));

        return temas;
    }

    private Map<String, String> crearTema(
            String id,
            String progresoId,
            String nombre) {

        Map<String, String> tema = new HashMap<>();

        tema.put("id", id);
        tema.put("progresoId", progresoId);
        tema.put("nombre", nombre);

        return tema;
    }

    // =====================================================
    // VALIDAR DOCENTE
    // =====================================================

    private Usuario obtenerDocente(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new RuntimeException("Usuario no autenticado.");
        }

        Usuario docente = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Docente no encontrado."));

        if (!"DOCENTE".equalsIgnoreCase(docente.getRol())) {

            throw new RuntimeException(
                    "Acceso exclusivo para docentes.");
        }

        return docente;
    }

    // =====================================================
    // VALIDAR PROPIEDAD DEL GRUPO
    // =====================================================

    private boolean perteneceAlDocente(
            Usuario docente,
            Grupo grupo) {

        if (grupo.getDocenteId() == null
                || !grupo.getDocenteId().equals(docente.getId())) {

            return false;
        }

        return docente.getGruposAsignados() != null
                && docente.getGruposAsignados().contains(
                        grupo.getCodigo());
    }
    
    
}
