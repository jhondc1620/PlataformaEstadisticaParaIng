
package com.estadistica.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.estadistica.model.Grupo;
import com.estadistica.model.ProgresoTema;
import com.estadistica.model.Usuario;
import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.ProgresoTemaRepository;
import com.estadistica.repository.UsuarioRepository;

@Controller
public class ProgresoController {

    private static final int SESIONES_POR_TEMA = 10;

    private final UsuarioRepository usuarioRepository;
    private final GrupoRepository grupoRepository;
    private final ProgresoTemaRepository progresoTemaRepository;

    public ProgresoController(
            UsuarioRepository usuarioRepository,
            GrupoRepository grupoRepository,
            ProgresoTemaRepository progresoTemaRepository) {

        this.usuarioRepository = usuarioRepository;
        this.grupoRepository = grupoRepository;
        this.progresoTemaRepository = progresoTemaRepository;
    }

    @GetMapping("/mi-progreso")
    public String mostrarMiProgreso(
            Authentication authentication,
            Model model) {

        // 1. Obtener estudiante autenticado
        Usuario estudiante = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("No se encontró el estudiante"));

        model.addAttribute("correoUsuario", authentication.getName());

		
		        // 2. Obtener grupo actual del estudiante
		        Grupo grupo = grupoRepository
		                .findFirstByEstudiantesIdsContaining(estudiante.getId())
		                .orElse(null);
		
		        // 3. Consultar únicamente el progreso del aula actual
		        List<ProgresoTema> registros;
		
		        if (grupo != null) {
		
		            registros = progresoTemaRepository
		                    .findAllByUsuarioIdAndGrupoId(
		                            estudiante.getId(),
		                            grupo.getId());
		
		        } else {
		
		            // Si no pertenece a un aula, no mostrar progreso anterior
		            registros = new ArrayList<>();
		        }


        // Consolidar secciones completadas por temática
        Map<String, Set<String>> progresoPorTema = new HashMap<>();

        for (ProgresoTema registro : registros) {

            if (registro.getTema() == null) {
                continue;
            }

            progresoPorTema
                    .computeIfAbsent(registro.getTema(), k -> new HashSet<>());

            if (registro.getCompletadas() != null) {
                progresoPorTema.get(registro.getTema())
                        .addAll(registro.getCompletadas());
            }
        }

        // 4. Construir información de los tres módulos
        List<Map<String, Object>> modulos = new ArrayList<>();

        int sesionesCompletadasGeneral = 0;
        int sesionesDisponiblesGeneral = 0;

        for (int numero = 1; numero <= 3; numero++) {

            Grupo.ConfiguracionModulo configuracion =
                    grupo != null ? grupo.obtenerModulo(numero) : null;

            boolean moduloHabilitado =
                    configuracion != null && configuracion.isHabilitado();

            List<String> temasHabilitados =
                    configuracion != null
                            && configuracion.getTemasHabilitados() != null
                                    ? configuracion.getTemasHabilitados()
                                    : new ArrayList<>();

            Map<String, Object> modulo = new LinkedHashMap<>();

            modulo.put("numero", numero);
            modulo.put("nombre", obtenerNombreModulo(numero));
            modulo.put("descripcion", obtenerDescripcionModulo(numero));
            modulo.put("habilitado", moduloHabilitado);

            List<Map<String, Object>> temasDetalle = new ArrayList<>();

            int sesionesCompletadasModulo = 0;
            int sesionesDisponiblesModulo = 0;

            // Solo mostrar porcentajes si el módulo está habilitado
            if (moduloHabilitado) {

                for (Map<String, String> temaCatalogo :
                        construirTemasModulo(numero)) {

                    String idTema = temaCatalogo.get("id");
                    String idProgreso = temaCatalogo.get("progresoId");

                    boolean temaHabilitado =
                            temasHabilitados.contains(idTema);

                    Map<String, Object> tema = new LinkedHashMap<>();

                    tema.put("id", idTema);
                    tema.put("nombre", temaCatalogo.get("nombre"));
                    tema.put("habilitado", temaHabilitado);

                    if (temaHabilitado) {

                        Set<String> completadas =
                                progresoPorTema.getOrDefault(
                                        idProgreso,
                                        new HashSet<>());

                        int cantidadCompletadas = Math.min(
                                completadas.size(),
                                SESIONES_POR_TEMA);

                        int porcentaje = Math.round(
                                cantidadCompletadas * 100.0f
                                        / SESIONES_POR_TEMA);

                        tema.put("completadas", cantidadCompletadas);
                        tema.put("totalSesiones", SESIONES_POR_TEMA);
                        tema.put("porcentaje", porcentaje);

                        sesionesCompletadasModulo += cantidadCompletadas;
                        sesionesDisponiblesModulo += SESIONES_POR_TEMA;

                    } else {
                        // Las temáticas bloqueadas no cuentan en el cálculo
                        tema.put("completadas", 0);
                        tema.put("totalSesiones", SESIONES_POR_TEMA);
                        tema.put("porcentaje", null);
                    }

                    temasDetalle.add(tema);
                }
            }

            int porcentajeModulo = 0;

            if (sesionesDisponiblesModulo > 0) {
                porcentajeModulo = Math.round(
                        sesionesCompletadasModulo * 100.0f
                                / sesionesDisponiblesModulo);
            }

            modulo.put("temas", temasDetalle);
            modulo.put("porcentaje", porcentajeModulo);
            modulo.put("sesionesCompletadas", sesionesCompletadasModulo);
            modulo.put("sesionesDisponibles", sesionesDisponiblesModulo);

            modulos.add(modulo);

            // El módulo bloqueado no participa en el progreso general
            if (moduloHabilitado) {
                sesionesCompletadasGeneral += sesionesCompletadasModulo;
                sesionesDisponiblesGeneral += sesionesDisponiblesModulo;
            }
        }

        // 5. Calcular progreso general del curso
        int progresoGeneral = 0;

        if (sesionesDisponiblesGeneral > 0) {
            progresoGeneral = Math.round(
                    sesionesCompletadasGeneral * 100.0f
                            / sesionesDisponiblesGeneral);
        }

        model.addAttribute("modulos", modulos);
        model.addAttribute("progresoGeneral", progresoGeneral);
        model.addAttribute(
                "sesionesCompletadasGeneral",
                sesionesCompletadasGeneral);
        model.addAttribute(
                "sesionesDisponiblesGeneral",
                sesionesDisponiblesGeneral);

        return "mi-progreso";
    }

    private String obtenerNombreModulo(int numero) {

        switch (numero) {
            case 1:
                return "Estadística descriptiva";
            case 2:
                return "Medidas descriptivas";
            case 3:
                return "Fundamentos de probabilidad";
            default:
                return "Módulo";
        }
    }

    private String obtenerDescripcionModulo(int numero) {

        switch (numero) {
            case 1:
                return "Organización, representación y análisis de datos.";
            case 2:
                return "Medidas de tendencia central, posición y variabilidad.";
            case 3:
                return "Técnicas de conteo y cálculo de probabilidades.";
            default:
                return "";
        }
    }

    private List<Map<String, String>> construirTemasModulo(int numero) {

        List<Map<String, String>> temas = new ArrayList<>();

        switch (numero) {

            case 1:
                temas.add(crearTema(
                        "diagrama-puntos",
                        "diagrama-puntos",
                        "Diagrama de puntos"));

                temas.add(crearTema(
                        "tallos-hojas",
                        "diagrama-tallos-hojas",
                        "Diagrama de tallos y hojas"));

                temas.add(crearTema(
                        "histograma",
                        "histograma",
                        "Histograma"));
                break;

            case 2:
            	temas.add(crearTema("media", "media-aritmetica", "Media aritmética"));
                temas.add(crearTema("moda", "moda", "Moda"));
                temas.add(crearTema("mediana", "mediana", "Mediana"));
                temas.add(crearTema(
                        "media-geometrica",
                        "media-geometrica",
                        "Media geométrica"));
                temas.add(crearTema("cuartiles", "cuartiles", "Cuartiles"));
                temas.add(crearTema(
                        "percentiles",
                        "percentiles",
                        "Percentiles"));
                temas.add(crearTema("varianza", "varianza", "Varianza"));
                temas.add(crearTema(
                        "desviacion-estandar",
                        "desviacion-estandar",
                        "Desviación estándar"));
                temas.add(crearTema(
                        "coeficiente-variacion",
                        "coeficiente-variacion",
                        "Coeficiente de variación"));
                temas.add(crearTema(
                        "boxplot",
                        "boxplot",
                        "Diagrama de caja y bigotes"));
                break;

            case 3:
                temas.add(crearTema(
                        "combinaciones",
                        "combinaciones",
                        "Combinaciones"));
                temas.add(crearTema(
                        "permutaciones",
                        "permutaciones",
                        "Permutaciones"));
                temas.add(crearTema(
                        "variaciones",
                        "variaciones",
                        "Variaciones"));
                temas.add(crearTema(
                        "regla-suma",
                        "regla-suma",
                        "Regla de la suma"));
                temas.add(crearTema(
                        "regla-producto",
                        "regla-producto",
                        "Regla del producto"));
                temas.add(crearTema(
                        "regla-laplace",
                        "regla-laplace",
                        "Regla de Laplace"));
                temas.add(crearTema(
                        "teoria-conjuntos",
                        "teoria-conjuntos",
                        "Teoría de conjuntos"));
                break;

            default:
                break;
        }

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
}
