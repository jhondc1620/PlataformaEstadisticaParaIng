
package com.estadistica.controller;

import com.estadistica.model.Usuario;
import com.estadistica.repository.UsuarioRepository;

import java.util.Locale;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/perfil")
public class PerfilController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public PerfilController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private Usuario obtenerEstudiante(Authentication authentication) {
        if (authentication == null) {
            throw new RuntimeException("Sesión no válida");
        }

        Usuario estudiante = usuarioRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                    new RuntimeException("No se encontró el usuario"));

        if (!"ESTUDIANTE".equalsIgnoreCase(estudiante.getRol())) {
            throw new RuntimeException("Acceso no autorizado");
        }

        return estudiante;
    }

    @PostMapping("/actualizar-dashboard")
    public String actualizarPerfil(
            Authentication authentication,
            @RequestParam String nombre,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String passwordActual,
            @RequestParam(required = false) String passwordNueva,
            @RequestParam(required = false) String passwordConfirmar,
            RedirectAttributes redirect) {

        Usuario estudiante = obtenerEstudiante(authentication);

        // Validar nombre
        if (nombre == null || nombre.trim().isEmpty()) {
            redirect.addFlashAttribute("mensajeModal",
                    "El nombre es obligatorio.");
            redirect.addFlashAttribute("tipoMensajeModal", "error");
            redirect.addFlashAttribute("abrirModalPerfil", true);
            return "redirect:/dashboard";
        }

        if (nombre.trim().length() > 100) {
            redirect.addFlashAttribute("mensajeModal",
                    "El nombre no puede superar los 100 caracteres.");
            redirect.addFlashAttribute("tipoMensajeModal", "error");
            redirect.addFlashAttribute("abrirModalPerfil", true);
            return "redirect:/dashboard";
        }

        if (telefono != null && telefono.trim().length() > 20) {
            redirect.addFlashAttribute("mensajeModal",
                    "El teléfono no puede superar los 20 caracteres.");
            redirect.addFlashAttribute("tipoMensajeModal", "error");
            redirect.addFlashAttribute("abrirModalPerfil", true);
            return "redirect:/dashboard";
        }

        // Comprobar si el estudiante quiere cambiar su contraseña
        boolean quiereCambiarPassword =
                (passwordActual != null && !passwordActual.isBlank())
                || (passwordNueva != null && !passwordNueva.isBlank())
                || (passwordConfirmar != null && !passwordConfirmar.isBlank());

        // Validaciones de contraseña antes de guardar cualquier cambio
        if (quiereCambiarPassword) {

            if (passwordActual == null || passwordActual.isBlank()
                    || !passwordEncoder.matches(
                            passwordActual, estudiante.getPassword())) {

                redirect.addFlashAttribute("mensajeModal",
                        "La contraseña actual no coincide. Verifica tu contraseña e inténtalo nuevamente.");
                redirect.addFlashAttribute("tipoMensajeModal", "error");
                redirect.addFlashAttribute("abrirModalPerfil", true);

                return "redirect:/dashboard";
            }

            if (passwordNueva == null || passwordNueva.length() < 8) {
                redirect.addFlashAttribute("mensajeModal",
                        "La nueva contraseña debe tener al menos 8 caracteres.");
                redirect.addFlashAttribute("tipoMensajeModal", "error");
                redirect.addFlashAttribute("abrirModalPerfil", true);

                return "redirect:/dashboard";
            }

            if (!passwordNueva.equals(passwordConfirmar)) {
                redirect.addFlashAttribute("mensajeModal",
                        "La confirmación no coincide con la nueva contraseña.");
                redirect.addFlashAttribute("tipoMensajeModal", "error");
                redirect.addFlashAttribute("abrirModalPerfil", true);

                return "redirect:/dashboard";
            }
        }

        // Guardar información personal
        estudiante.setNombre(nombre.trim());

        estudiante.setTelefono(
                telefono == null || telefono.trim().isEmpty()
                        ? null : telefono.trim()
        );

        // Cambiar contraseña únicamente si pasó todas las validaciones
        if (quiereCambiarPassword) {
            estudiante.setPassword(passwordEncoder.encode(passwordNueva));
        }

        usuarioRepository.save(estudiante);

        redirect.addFlashAttribute("mensajeModal",
                quiereCambiarPassword
                        ? "Tu perfil y contraseña se actualizaron correctamente."
                        : "Tu información personal se actualizó correctamente.");

        redirect.addFlashAttribute("tipoMensajeModal", "exito");
        redirect.addFlashAttribute("abrirModalPerfil", true);

        return "redirect:/dashboard";
    }

		
		@PostMapping("/cambiar-password")
		public String cambiarPassword(
		        Authentication authentication,
		        @RequestParam String passwordActual,
		        @RequestParam String passwordNueva,
		        @RequestParam String confirmarPassword,
		        RedirectAttributes redirect) {
		
		    Usuario estudiante = obtenerEstudiante(authentication);
		
		    // 1. Verificar que la contraseña actual sea correcta
		    if (passwordActual == null || passwordActual.isBlank()
		            || !passwordEncoder.matches(
		                    passwordActual,
		                    estudiante.getPassword())) {
		
		        redirect.addFlashAttribute(
		                "errorPassword",
		                "La contraseña actual es incorrecta. Verifica e inténtalo nuevamente."
		        );
		
		        redirect.addFlashAttribute("abrirModalPerfil", true);
		
		        return "redirect:/dashboard";
		    }
		
		    // 2. Validar longitud de la nueva contraseña
		    if (passwordNueva == null || passwordNueva.length() < 8) {
		
		        redirect.addFlashAttribute(
		                "errorPassword",
		                "La nueva contraseña debe tener al menos 8 caracteres."
		        );
		
		        redirect.addFlashAttribute("abrirModalPerfil", true);
		
		        return "redirect:/dashboard";
		    }
		
		    // 3. Verificar que las nuevas contraseñas coincidan
		    if (!passwordNueva.equals(confirmarPassword)) {
		
		        redirect.addFlashAttribute(
		                "errorPassword",
		                "Las nuevas contraseñas no coinciden."
		        );
		
		        redirect.addFlashAttribute("abrirModalPerfil", true);
		
		        return "redirect:/dashboard";
		    }
		
		    // 4. Guardar la nueva contraseña cifrada con BCrypt
		    estudiante.setPassword(passwordEncoder.encode(passwordNueva));
		
		    usuarioRepository.save(estudiante);
		
		    redirect.addFlashAttribute(
		            "mensajePassword",
		            "¡Contraseña actualizada correctamente!"
		    );
		
		    redirect.addFlashAttribute("abrirModalPerfil", true);
		
		    return "redirect:/dashboard";
		}
		
		@PostMapping("/docente/actualizar-dashboard")
		public String actualizarPerfilDocente(

		        Authentication authentication,

		        @RequestParam String nombre,

		        @RequestParam(required = false) String telefono,

		        @RequestParam(required = false) String passwordActual,

		        @RequestParam(required = false) String passwordNueva,

		        @RequestParam(required = false) String passwordConfirmar,

		        @RequestParam String correo,

		        RedirectAttributes redirect) {

		    Usuario docente = usuarioRepository
		            .findByCorreoIgnoreCase(authentication.getName())
		            .orElseThrow(() ->
		                    new RuntimeException("No se encontró el docente"));

		    if (!"DOCENTE".equalsIgnoreCase(docente.getRol())) {
		        throw new RuntimeException("Acceso no autorizado");
		    }

		    // Validar nombre
		    if (nombre == null || nombre.trim().isEmpty()) {
		        return errorPerfilDocente(redirect, "El nombre es obligatorio.");
		    }

		    if (nombre.trim().length() > 100) {
		        return errorPerfilDocente(redirect,
		                "El nombre no puede superar los 100 caracteres.");
		    }

		    // Validar teléfono
		    if (telefono != null && telefono.trim().length() > 20) {
		        return errorPerfilDocente(redirect,
		                "El teléfono no puede superar los 20 caracteres.");
		    }

		    // Validar correo
		    if (correo == null || correo.trim().isEmpty()) {
		        return errorPerfilDocente(redirect,
		                "El correo electrónico es obligatorio.");
		    }

		    String nuevoCorreo = correo.trim().toLowerCase(Locale.ROOT);

		    if (!nuevoCorreo.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
		        return errorPerfilDocente(redirect,
		                "Ingresa un correo electrónico válido.");
		    }

		    if (nuevoCorreo.length() > 150) {
		        return errorPerfilDocente(redirect,
		                "El correo no puede superar los 150 caracteres.");
		    }

		    // Verificar que el correo no pertenezca a otro usuario
		    Optional<Usuario> usuarioConCorreo =
		            usuarioRepository.findByCorreoIgnoreCase(nuevoCorreo);

		    if (usuarioConCorreo.isPresent()
		            && !usuarioConCorreo.get().getId().equals(docente.getId())) {

		        return errorPerfilDocente(redirect,
		                "Este correo electrónico ya está registrado por otro usuario.");
		    }

		    // Verificar si desea cambiar la contraseña
		    boolean quiereCambiarPassword =
		            (passwordActual != null && !passwordActual.isBlank())
		            || (passwordNueva != null && !passwordNueva.isBlank())
		            || (passwordConfirmar != null && !passwordConfirmar.isBlank());

		    if (quiereCambiarPassword) {

		        if (passwordActual == null || passwordActual.isBlank()
		                || !passwordEncoder.matches(
		                        passwordActual, docente.getPassword())) {

		            return errorPerfilDocente(redirect,
		                    "La contraseña actual no coincide. Verifica e inténtalo nuevamente.");
		        }

		        if (passwordNueva == null || passwordNueva.length() < 8) {
		            return errorPerfilDocente(redirect,
		                    "La nueva contraseña debe tener al menos 8 caracteres.");
		        }

		        if (!passwordNueva.equals(passwordConfirmar)) {
		            return errorPerfilDocente(redirect,
		                    "La confirmación no coincide con la nueva contraseña.");
		        }
		    }

		    // Actualizar información del docente
		    docente.setNombre(nombre.trim());
		    docente.setCorreo(nuevoCorreo);

		    docente.setTelefono(
		            telefono == null || telefono.trim().isEmpty()
		                    ? null : telefono.trim()
		    );

		    if (quiereCambiarPassword) {
		        docente.setPassword(passwordEncoder.encode(passwordNueva));
		    }

		    // Guardar cambios en MongoDB
		    usuarioRepository.save(docente);
		 // Actualizar también el correo del usuario que permanece en la sesión
		    if (authentication.getPrincipal() instanceof Usuario usuarioSesion) {
		        usuarioSesion.setCorreo(nuevoCorreo);
		        usuarioSesion.setNombre(docente.getNombre());
		    }

		    redirect.addFlashAttribute("abrirModalDocente", true);

		    redirect.addFlashAttribute("mensajeModalDocente",
		            quiereCambiarPassword
		                    ? "Tu perfil, correo y contraseña se actualizaron correctamente."
		                    : "Tu información personal y correo se actualizaron correctamente.");

		    redirect.addFlashAttribute("tipoMensajeDocente", "exito");

		    return "redirect:/docente/dashboard";
		}


		private String errorPerfilDocente(
		        RedirectAttributes redirect,
		        String mensaje) {

		    redirect.addFlashAttribute("abrirModalDocente", true);
		    redirect.addFlashAttribute("mensajeModalDocente", mensaje);
		    redirect.addFlashAttribute("tipoMensajeDocente", "error");

		    return "redirect:/docente/dashboard";
		}
}
