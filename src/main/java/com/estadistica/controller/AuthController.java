
package com.estadistica.controller;

import com.estadistica.model.Grupo;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.estadistica.model.ProgresoTema;
import com.estadistica.model.Usuario;
import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.InvitacionRepository;
import com.estadistica.repository.ProgresoTemaRepository;
import com.estadistica.repository.UsuarioRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.estadistica.service.CertificadoService;
import com.estadistica.model.Certificado;

@Controller
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final GrupoRepository grupoRepository;
    private final InvitacionRepository invitacionRepository;
    private final ProgresoTemaRepository progresoTemaRepository;

    private final CertificadoService certificadoService;


    private static final int SESIONES_POR_TEMA = 10;

		
		public AuthController(
		        UsuarioRepository usuarioRepository,
		        GrupoRepository grupoRepository,
		        InvitacionRepository invitacionRepository,
		        ProgresoTemaRepository progresoTemaRepository,
		        CertificadoService certificadoService) {
		
		    this.usuarioRepository = usuarioRepository;
		    this.grupoRepository = grupoRepository;
		    this.invitacionRepository = invitacionRepository;
		    this.progresoTemaRepository = progresoTemaRepository;
		    this.certificadoService = certificadoService;
		}


 

@GetMapping("/dashboard")
public String mostrarDashboardEstudiante(
        Authentication authentication,
        Model model) {

    model.addAttribute("correoUsuario", authentication.getName());

    Usuario estudiante = usuarioRepository
            .findByCorreoIgnoreCase(authentication.getName())
            .orElseThrow(() ->
                    new RuntimeException("No se encontró el estudiante"));

    // DATOS PARA LA VENTANA FLOTANTE DEL PERFIL
    model.addAttribute("perfilUsuario", estudiante);

    Grupo grupo = grupoRepository
            .findFirstByEstudiantesIdsContaining(estudiante.getId())
            .orElse(null);

    model.addAttribute("grupo", grupo);

    // DESDE AQUÍ CONSERVA TODO TU CÓDIGO ACTUAL
    // Construcción de temas, cálculo de progreso, etc.


        Map<Integer, List<Map<String, String>>> temasPorModulo =
                construirTemasPorModulo();

        model.addAttribute("temasPorModulo", temasPorModulo);


     // Consultar únicamente los progresos del estudiante
     // correspondientes a su grupo actual.
     List<ProgresoTema> registros;

     if (grupo != null) {

         registros = progresoTemaRepository
                 .findAllByUsuarioIdAndGrupoId(
                         estudiante.getId(),
                         grupo.getId()
                 );

     } else {

         // Si no pertenece a ningún grupo, su progreso es cero.
         registros = new ArrayList<>();
     }

     // Unificar las secciones completadas por cada tema.
     Map<String, Set<String>> progresoPorTema = new HashMap<>();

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

     int sesionesCompletadasGeneral = 0;
     int sesionesDisponiblesGeneral = 0;


     // Calcular el avance de los tres módulos.

     for (int numero = 1; numero <= 3; numero++) {

         Grupo.ConfiguracionModulo modulo =
                 grupo != null ? grupo.obtenerModulo(numero) : null;

         boolean habilitado =
                 modulo != null && modulo.isHabilitado();

         List<String> temasHabilitados =
                 modulo != null && modulo.getTemasHabilitados() != null
                         ? modulo.getTemasHabilitados()
                         : new ArrayList<>();

         model.addAttribute("modulo" + numero + "Habilitado", habilitado);

         model.addAttribute(
                 "temasModulo" + numero + "Habilitados",
                 temasHabilitados
         );

         int sesionesCompletadasModulo = 0;

         // Obtener todas las temáticas del módulo.
         List<Map<String, String>> temas =
                 temasPorModulo.get(numero);

         // Todas las temáticas cuentan para el porcentaje general,
         // estén habilitadas o no.
         int sesionesDisponiblesModulo =
                 temas.size() * SESIONES_POR_TEMA;

         // Solo se contabilizan sesiones completadas de temas habilitados.
         if (habilitado) {

             for (Map<String, String> tema : temas) {

                 String idTema = tema.get("id");
                 String idProgreso = tema.get("progresoId");

                 // Solo cuentan los temas habilitados por el docente.
                 if (!temasHabilitados.contains(idTema)) {
                     continue;
                 }

                 Set<String> completadas =
                         progresoPorTema.getOrDefault(
                                 idProgreso,
                                 new HashSet<>()
                         );

                 // Evitar contar más de diez sesiones por tema.
                 int cantidadCompletadas = Math.min(
                         completadas.size(),
                         SESIONES_POR_TEMA
                 );

                 sesionesCompletadasModulo += cantidadCompletadas;
             }
         }

         // Porcentaje individual del módulo.
         int porcentajeModulo = Math.round(
                 sesionesCompletadasModulo * 100.0f
                         / sesionesDisponiblesModulo
         );

         model.addAttribute(
                 "progresoModulo" + numero,
                 porcentajeModulo
         );

         // Acumular el avance de todos los módulos.
         sesionesCompletadasGeneral += sesionesCompletadasModulo;

         sesionesDisponiblesGeneral += sesionesDisponiblesModulo;
     }

     // Progreso general del curso sobre las 200 sesiones.
     int progresoGeneral = 0;

     if (sesionesDisponiblesGeneral > 0) {

         progresoGeneral = Math.round(
                 sesionesCompletadasGeneral * 100.0f
                         / sesionesDisponiblesGeneral
         );
     }
		
		model.addAttribute("progresoGeneral", progresoGeneral);
		
		// Consultar el historial de certificados del estudiante.
		List<Certificado> misCertificados =
		        certificadoService.listarCertificadosEstudiante(
		                estudiante.getId()
		        );

		model.addAttribute("misCertificados", misCertificados);

		// Comprobar si puede solicitar el certificado del grupo actual.
		boolean puedeSolicitarCertificado = false;

		if (grupo != null) {
		    puedeSolicitarCertificado =
		            certificadoService.puedeObtenerCertificado(
		                    estudiante.getId(),
		                    grupo.getId()
		            );
		}

		model.addAttribute(
		        "puedeSolicitarCertificado",
		        puedeSolicitarCertificado
		);

		return "dashboard";

    }


    // =========================
    // CATÁLOGO DE TEMAS
    // =========================

    private Map<Integer, List<Map<String, String>>> construirTemasPorModulo() {

        Map<Integer, List<Map<String, String>>> temas = new HashMap<>();

        // MÓDULO 1: ESTADÍSTICA DESCRIPTIVA
        temas.put(1, List.of(

                crearTema("diagrama-puntos", "diagrama-puntos",
                        "Diagrama de puntos"),

                crearTema("tallos-hojas", "diagrama-tallos-hojas",
                        "Diagrama de tallos y hojas"),

                crearTema("histograma", "histograma",
                        "Histograma")
        ));

        // MÓDULO 2: MEDIDAS DESCRIPTIVAS
        temas.put(2, List.of(

        		crearTema("media", "media-aritmetica", "Media aritmética"),
        		
                crearTema("moda", "moda", "Moda"),

                crearTema("mediana", "mediana", "Mediana"),

                crearTema("media-geometrica", "media-geometrica",
                        "Media geométrica"),

                crearTema("cuartiles", "cuartiles", "Cuartiles"),

                crearTema("percentiles", "percentiles", "Percentiles"),

                crearTema("varianza", "varianza", "Varianza"),

                crearTema("desviacion-estandar", "desviacion-estandar",
                        "Desviación estándar"),

                crearTema("coeficiente-variacion", "coeficiente-variacion",
                        "Coeficiente de variación"),

                crearTema("boxplot", "boxplot",
                        "Diagrama de caja y bigotes")
        ));

        // MÓDULO 3: FUNDAMENTOS DE PROBABILIDAD
        temas.put(3, List.of(

                crearTema("combinaciones", "combinaciones",
                        "Combinaciones"),

                crearTema("permutaciones", "permutaciones",
                        "Permutaciones"),

                crearTema("variaciones", "variaciones",
                        "Variaciones"),

                crearTema("regla-suma", "regla-suma",
                        "Regla de la suma"),

                crearTema("regla-producto", "regla-producto",
                        "Regla del producto"),

                crearTema("regla-laplace", "regla-laplace",
                        "Regla de Laplace"),

                crearTema("teoria-conjuntos", "teoria-conjuntos",
                        "Teoría de conjuntos")
        ));

        return temas;
    }

    // Método auxiliar para crear cada temática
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

    // =========================
    // DASHBOARD DOCENTE
    // =========================

    @GetMapping("/docente/dashboard")
    public String mostrarDashboardDocente(
            Authentication authentication,
            Model model) {

    	Usuario docente = usuarioRepository
    	        .findByCorreoIgnoreCase(authentication.getName())
    	        .orElseThrow(() ->
    	                new RuntimeException("No se encontró el docente"));

    	model.addAttribute("perfilUsuario", docente);

        List<Grupo> grupos = new ArrayList<>();

        if (docente.getGruposAsignados() != null) {

            for (String codigo : docente.getGruposAsignados()) {

                Grupo grupo = grupoRepository
                        .findByDocenteIdAndCodigo(docente.getId(), codigo)
                        .orElseGet(() -> {

                            Grupo nuevo = new Grupo();

                            nuevo.setCodigo(codigo);
                            nuevo.setDocenteId(docente.getId());

                            return grupoRepository.save(nuevo);
                        });

                grupos.add(grupo);
            }
        }

        int totalEstudiantes = grupos.stream()
                .mapToInt(grupo ->
                        grupo.getEstudiantesIds() == null
                                ? 0
                                : grupo.getEstudiantesIds().size())
                .sum();

        int solicitudesPendientes = grupos.stream()
                .mapToInt(grupo ->
                        invitacionRepository.findByGrupoIdAndEstado(
                                grupo.getId(),
                                "PENDIENTE"
                        ).size())
                .sum();

        model.addAttribute("correoUsuario", authentication.getName());
        model.addAttribute("gruposAsignados", grupos);
        model.addAttribute("totalGrupos", grupos.size());
        model.addAttribute("totalEstudiantes", totalEstudiantes);
        model.addAttribute("solicitudesPendientes", solicitudesPendientes);

        return "docente/dashboarddocente";
    }

    // =========================
    // DASHBOARD ADMINISTRADOR
    // =========================

    @GetMapping("/admin/dashboard")
    public String mostrarDashboardAdmin(
            Authentication authentication,
            Model model) {

        model.addAttribute("correoUsuario", authentication.getName());

        model.addAttribute(
                "totalDocentes",
                usuarioRepository.findByRolIgnoreCase("DOCENTE").size()
        );

        model.addAttribute(
                "totalEstudiantes",
                usuarioRepository.findByRolIgnoreCase("ESTUDIANTE").size()
        );

        model.addAttribute(
                "totalUsuarios",
                usuarioRepository.count()
        );

        return "admin/dashboard";
    }
    
		 // =========================
		 // ASISTENTE DE IA - MARIO
		 // =========================
		
		 @GetMapping("/asistente")
		 public String mostrarAsistente(
		         Authentication authentication,
		         Model model) {
		
		     Usuario estudiante = usuarioRepository
		             .findByCorreoIgnoreCase(authentication.getName())
		             .orElseThrow(() ->
		                     new RuntimeException("No se encontró el estudiante"));
		
		     model.addAttribute("correoUsuario", authentication.getName());
		     model.addAttribute("perfilUsuario", estudiante);
		
		     return "asistente";
		 }
		 

@PostMapping("/certificados/emitir/{grupoId}")
public String emitirCertificado(
        @PathVariable String grupoId,
        Authentication authentication,
        RedirectAttributes redirectAttributes) {

    try {
        Usuario estudiante = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No se encontró al estudiante."));

        certificadoService.emitirCertificado(
                estudiante.getId(),
                grupoId
        );

        redirectAttributes.addFlashAttribute(
                "mensajeCertificado",
                "¡Felicitaciones! Tu certificado ha sido emitido correctamente."
        );

    } catch (IllegalStateException e) {

        redirectAttributes.addFlashAttribute(
                "errorCertificado",
                e.getMessage()
        );
    }

    return "redirect:/dashboard";
}


}
