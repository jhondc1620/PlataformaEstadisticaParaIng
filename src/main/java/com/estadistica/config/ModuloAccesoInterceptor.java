
package com.estadistica.config;

import com.estadistica.model.Grupo;
import com.estadistica.model.Usuario;
import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class ModuloAccesoInterceptor implements HandlerInterceptor {

    private final UsuarioRepository usuarioRepository;
    private final GrupoRepository grupoRepository;

    public ModuloAccesoInterceptor(
            UsuarioRepository usuarioRepository,
            GrupoRepository grupoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.grupoRepository = grupoRepository;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {

        String ruta = request.getRequestURI();
        String contexto = request.getContextPath();

        if (ruta.startsWith(contexto)) {
            ruta = ruta.substring(contexto.length());
        }

        // Obtener el número del módulo desde la URL.
        String[] partes = ruta.split("/");

        if (partes.length < 3) {
            return true;
        }

        int numeroModulo;

        try {
            numeroModulo = Integer.parseInt(partes[2]);
        } catch (NumberFormatException e) {
            return true;
        }

        if (numeroModulo < 1 || numeroModulo > 3) {
            return true;
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            response.sendRedirect(contexto + "/login");
            return false;
        }

        Optional<Usuario> resultadoUsuario =
                usuarioRepository.findByCorreoIgnoreCase(
                        authentication.getName());

        if (resultadoUsuario.isEmpty()) {
            response.sendRedirect(contexto + "/dashboard");
            return false;
        }

        Usuario estudiante = resultadoUsuario.get();

        // Esta validación aplica exclusivamente a estudiantes.
        if (!"ESTUDIANTE".equalsIgnoreCase(estudiante.getRol())) {
            return true;
        }

        // Buscar el grupo al que pertenece el estudiante.
        Optional<Grupo> resultadoGrupo =
                grupoRepository.findFirstByEstudiantesIdsContaining(
                        estudiante.getId());

        if (resultadoGrupo.isEmpty()) {
            response.sendRedirect(
                    contexto + "/dashboard?sinGrupo=true");
            return false;
        }

        Grupo grupo = resultadoGrupo.get();

        Grupo.ConfiguracionModulo modulo =
                grupo.obtenerModulo(numeroModulo);

        // Si no existe la configuración o está bloqueado, denegar.
        if (modulo == null || !modulo.isHabilitado()) {
            response.sendRedirect(
                    contexto + "/dashboard?moduloBloqueado=" + numeroModulo);
            return false;
        }

        return true;
    }
}
