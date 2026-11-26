
package com.estadistica.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.estadistica.model.Grupo;
import com.estadistica.model.Usuario;
import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.UsuarioRepository;

@Controller
public class ModuloController {

    private final UsuarioRepository usuarioRepository;
    private final GrupoRepository grupoRepository;

    public ModuloController(
            UsuarioRepository usuarioRepository,
            GrupoRepository grupoRepository) {

        this.usuarioRepository = usuarioRepository;
        this.grupoRepository = grupoRepository;
    }

    // ==========================================
    // PÁGINA PRINCIPAL DE CADA MÓDULO
    // ==========================================

    @GetMapping("/modulos/{numero}")
    public String mostrarModulo(
            @PathVariable int numero,
            Authentication authentication,
            Model model) {

        if (numero < 1 || numero > 3) {
            return "redirect:/dashboard";
        }

        Grupo grupo = obtenerGrupoEstudiante(authentication);

        if (!moduloHabilitado(grupo, numero)) {
            return "redirect:/dashboard?moduloBloqueado";
        }

        Grupo.ConfiguracionModulo modulo =
                grupo.obtenerModulo(numero);

        model.addAttribute(
                "temasHabilitados",
                modulo.getTemasHabilitados() != null
                        ? modulo.getTemasHabilitados()
                        : new ArrayList<>()
        );

        return "modulos/modulo" + numero;
    }

    // ==========================================
    // MÓDULO 1
    // ==========================================

    

    @GetMapping("/modulos/1/tallos-hojas")
    public String tallosHojas(Authentication auth) {
        return abrirTema(
                auth, 1, "tallos-hojas",
                "modulos/modulo1/tallos-hojas");
    }

    @GetMapping("/modulos/1/histograma")
    public String histograma(Authentication auth) {
        return abrirTema(
                auth, 1, "histograma",
                "modulos/modulo1/histograma");
    }

    // ==========================================
    // MÓDULO 2
    // ==========================================

    @GetMapping("/modulos/2/tendencia-central")
    public String tendenciaCentral(Authentication auth) {
        return abrirModulo(
                auth, 2, "modulos/modulo2/tendencia-central");
    }

    @GetMapping("/modulos/2/media")
    public String media(Authentication auth) {
        return abrirTema(
                auth, 2, "media", "modulos/modulo2/media");
    }

    @GetMapping("/modulos/2/moda")
    public String moda(Authentication auth) {
        return abrirTema(
                auth, 2, "moda", "modulos/modulo2/moda");
    }

    @GetMapping("/modulos/2/mediana")
    public String mediana(Authentication auth) {
        return abrirTema(
                auth, 2, "mediana", "modulos/modulo2/mediana");
    }

    @GetMapping("/modulos/2/media-geometrica")
    public String mediaGeometrica(Authentication auth) {
        return abrirTema(
                auth, 2, "media-geometrica",
                "modulos/modulo2/media-geometrica");
    }

    @GetMapping("/modulos/2/cuartiles")
    public String cuartiles(Authentication auth) {
        return abrirTema(
                auth, 2, "cuartiles",
                "modulos/modulo2/cuartiles");
    }

    @GetMapping("/modulos/2/percentiles")
    public String percentiles(Authentication auth) {
        return abrirTema(
                auth, 2, "percentiles",
                "modulos/modulo2/percentiles");
    }

    @GetMapping("/modulos/2/varianza")
    public String varianza(Authentication auth) {
        return abrirTema(
                auth, 2, "varianza",
                "modulos/modulo2/varianza");
    }

    @GetMapping("/modulos/2/desviacion-estandar")
    public String desviacionEstandar(Authentication auth) {
        return abrirTema(
                auth, 2, "desviacion-estandar",
                "modulos/modulo2/desviacion-estandar");
    }

    @GetMapping("/modulos/2/coeficiente-variacion")
    public String coeficienteVariacion(Authentication auth) {
        return abrirTema(
                auth, 2, "coeficiente-variacion",
                "modulos/modulo2/coeficiente-variacion");
    }

    @GetMapping("/modulos/2/boxplot")
    public String boxplot(Authentication auth) {
        return abrirTema(
                auth, 2, "boxplot",
                "modulos/modulo2/boxplot");
    }

    // ==========================================
    // MÓDULO 3
    // ==========================================

    @GetMapping("/modulos/3/combinatoria")
    public String combinatoria(Authentication auth) {
        return abrirModulo(
                auth, 3, "modulos/modulo3/combinatoria");
    }

    @GetMapping("/modulos/3/combinaciones")
    public String combinaciones(Authentication auth) {
        return abrirTema(
                auth, 3, "combinaciones",
                "modulos/modulo3/combinaciones");
    }

    @GetMapping("/modulos/3/permutaciones")
    public String permutaciones(Authentication auth) {
        return abrirTema(
                auth, 3, "permutaciones",
                "modulos/modulo3/permutaciones");
    }

    @GetMapping("/modulos/3/variaciones")
    public String variaciones(Authentication auth) {
        return abrirTema(
                auth, 3, "variaciones",
                "modulos/modulo3/variaciones");
    }

    @GetMapping("/modulos/3/regla-suma")
    public String reglaSuma(Authentication auth) {
        return abrirTema(
                auth, 3, "regla-suma",
                "modulos/modulo3/regla-suma");
    }

    @GetMapping("/modulos/3/regla-producto")
    public String reglaProducto(Authentication auth) {
        return abrirTema(
                auth, 3, "regla-producto",
                "modulos/modulo3/regla-producto");
    }

    @GetMapping("/modulos/3/regla-laplace")
    public String reglaLaplace(Authentication auth) {
        return abrirTema(
                auth, 3, "regla-laplace",
                "modulos/modulo3/regla-laplace");
    }

    @GetMapping("/modulos/3/teoria-conjuntos")
    public String teoriaConjuntos(Authentication auth) {
        return abrirTema(
                auth, 3, "teoria-conjuntos",
                "modulos/modulo3/teoria-conjuntos");
    }

    // ==========================================
    // VALIDACIÓN DE ACCESO
    // ==========================================

    private String abrirTema(
            Authentication authentication,
            int numeroModulo,
            String temaId,
            String vista) {

        Grupo grupo = obtenerGrupoEstudiante(authentication);

        if (!moduloHabilitado(grupo, numeroModulo)) {
            return "redirect:/dashboard?moduloBloqueado";
        }

        Grupo.ConfiguracionModulo modulo =
                grupo.obtenerModulo(numeroModulo);

        List<String> temas = modulo.getTemasHabilitados();

        if (temas == null || !temas.contains(temaId)) {
            return "redirect:/modulos/" + numeroModulo
                    + "?temaBloqueado";
        }

        return vista;
    }

    // Para páginas intermedias que no son temas individuales
    private String abrirModulo(
            Authentication authentication,
            int numeroModulo,
            String vista) {

        Grupo grupo = obtenerGrupoEstudiante(authentication);

        if (!moduloHabilitado(grupo, numeroModulo)) {
            return "redirect:/dashboard?moduloBloqueado";
        }

        return vista;
    }

    private boolean moduloHabilitado(Grupo grupo, int numero) {

        if (grupo == null) {
            return false;
        }

        Grupo.ConfiguracionModulo modulo =
                grupo.obtenerModulo(numero);

        return modulo != null && modulo.isHabilitado();
    }

    private Grupo obtenerGrupoEstudiante(
            Authentication authentication) {

        if (authentication == null) {
            return null;
        }

        Usuario estudiante = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElse(null);

        if (estudiante == null) {
            return null;
        }

        return grupoRepository
                .findFirstByEstudiantesIdsContaining(estudiante.getId())
                .orElse(null);
    }
}
