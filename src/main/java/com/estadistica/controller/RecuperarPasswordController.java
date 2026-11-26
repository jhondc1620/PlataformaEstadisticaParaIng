
package com.estadistica.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.estadistica.model.TokenRecuperacion;
import com.estadistica.model.Usuario;
import com.estadistica.repository.TokenRecuperacionRepository;
import com.estadistica.repository.UsuarioRepository;
import com.estadistica.service.CorreoService;

@Controller
public class RecuperarPasswordController {

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final CorreoService correoService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.base-url:http://localhost:9216}")
    private String baseUrl;

    private final SecureRandom secureRandom = new SecureRandom();

    public RecuperarPasswordController(
            UsuarioRepository usuarioRepository,
            TokenRecuperacionRepository tokenRepository,
            CorreoService correoService,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.correoService = correoService;
        this.passwordEncoder = passwordEncoder;
    }

    // =====================================================
    // VERIFICAR SI EL USUARIO PUEDE RECUPERAR SU CONTRASEÑA
    // =====================================================

    private boolean puedeRecuperarPassword(Usuario usuario) {

        if (usuario == null || !usuario.estaActivo()) {
            return false;
        }

        String rol = usuario.getRol();

        return "ESTUDIANTE".equalsIgnoreCase(rol)
                || "DOCENTE".equalsIgnoreCase(rol);
    }

    // =====================================================
    // SOLICITAR RECUPERACIÓN DE CONTRASEÑA
    // =====================================================

    @PostMapping("/recuperar-password")
    public String solicitarRecuperacion(
            @RequestParam String correo,
            RedirectAttributes redirect) {

        if (correo == null || correo.isBlank()) {

            redirect.addFlashAttribute(
                    "errorRecuperacion",
                    "Debes ingresar un correo electrónico."
            );

            return "redirect:/login";
        }

        String correoNormalizado = correo.trim().toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioRepository
                .findByCorreoIgnoreCase(correoNormalizado)
                .orElse(null);

        // Permitir estudiantes y docentes activos.
        if (puedeRecuperarPassword(usuario)) {

            try {

                // Invalidar solicitudes anteriores.
                tokenRepository.deleteByCorreo(usuario.getCorreo());

                // Generar token seguro.
                byte[] bytes = new byte[32];
                secureRandom.nextBytes(bytes);

                String token = Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(bytes);

                // Guardar únicamente el hash del token.
                TokenRecuperacion registro = new TokenRecuperacion();

                registro.setCorreo(usuario.getCorreo());
                registro.setTokenHash(calcularHash(token));
                registro.setExpiracion(Instant.now().plusSeconds(900));
                registro.setUsado(false);

                tokenRepository.save(registro);

                // Construir enlace de recuperación.
                String enlace = baseUrl
                        + "/login?token=" + token;

                // Enviar correo al usuario.
                correoService.enviarEnlaceRecuperacion(
                        usuario.getCorreo(),
                        usuario.getNombre(),
                        enlace
                );

            } catch (Exception e) {

                redirect.addFlashAttribute(
                        "errorRecuperacion",
                        "No fue posible enviar el correo. Inténtalo nuevamente."
                );

                return "redirect:/login";
            }
        }

        // Mensaje genérico para no revelar si el correo existe.
        redirect.addFlashAttribute(
                "mensajeRecuperacion",
                "Si el correo corresponde a una cuenta activa de estudiante "
                + "o docente, recibirás instrucciones para restablecer "
                + "tu contraseña."
        );

        return "redirect:/login";
    }

    // =====================================================
    // MOSTRAR FORMULARIO DE NUEVA CONTRASEÑA
    // =====================================================

    @GetMapping("/login")
    public String mostrarFormularioRestablecimiento(
            @RequestParam(required = false) String token,
            Model model) {

        if (token != null && !token.isBlank()) {

            TokenRecuperacion registro = tokenRepository
                    .findByTokenHash(calcularHash(token))
                    .orElse(null);

            boolean valido = registro != null
                    && !registro.isUsado()
                    && registro.getExpiracion().isAfter(Instant.now());

            model.addAttribute("mostrarNuevaPassword", valido);
            model.addAttribute("tokenRecuperacion", token);

            if (!valido) {

                model.addAttribute(
                        "errorRecuperacion",
                        "El enlace ha vencido o ya fue utilizado. "
                        + "Solicita uno nuevo."
                );
            }
        }

        return "login";
    }

    // =====================================================
    // RESTABLECER CONTRASEÑA
    // =====================================================

    @PostMapping("/restablecer-password")
    public String restablecerPassword(
            @RequestParam String token,
            @RequestParam String passwordNueva,
            @RequestParam String confirmarPassword,
            RedirectAttributes redirect) {

        // Buscar el token.
        TokenRecuperacion registro = tokenRepository
                .findByTokenHash(calcularHash(token))
                .orElse(null);

        // Verificar vigencia y utilización.
        if (registro == null
                || registro.isUsado()
                || !registro.getExpiracion().isAfter(Instant.now())) {

            redirect.addFlashAttribute(
                    "errorRecuperacion",
                    "El enlace no es válido o ha vencido. Solicita uno nuevo."
            );

            return "redirect:/login";
        }

        // Validar longitud.
        if (passwordNueva == null || passwordNueva.length() < 8) {

            redirect.addFlashAttribute(
                    "errorRecuperacion",
                    "La contraseña debe tener al menos 8 caracteres."
            );

            return "redirect:/login?token=" + token;
        }

        // Validar confirmación.
        if (!passwordNueva.equals(confirmarPassword)) {

            redirect.addFlashAttribute(
                    "errorRecuperacion",
                    "Las contraseñas no coinciden."
            );

            return "redirect:/login?token=" + token;
        }

        // Buscar al usuario relacionado con el token.
        Usuario usuario = usuarioRepository
                .findByCorreoIgnoreCase(registro.getCorreo())
                .orElse(null);

        // Verificar nuevamente el rol y el estado de la cuenta.
        if (!puedeRecuperarPassword(usuario)) {

            redirect.addFlashAttribute(
                    "errorRecuperacion",
                    "No se pudo restablecer la contraseña."
            );

            return "redirect:/login";
        }

        // Guardar nueva contraseña cifrada con BCrypt.
        usuario.setPassword(passwordEncoder.encode(passwordNueva));

        usuarioRepository.save(usuario);

        // Marcar token como utilizado.
        registro.setUsado(true);
        tokenRepository.save(registro);

        // Confirmar operación.
        redirect.addFlashAttribute(
                "mensajePasswordRestablecida",
                "¡Tu contraseña se cambió correctamente! "
                + "Ya puedes iniciar sesión con tu nueva contraseña."
        );

        return "redirect:/login";
    }

    // =====================================================
    // GENERAR HASH SHA-256 DEL TOKEN
    // =====================================================

    private String calcularHash(String token) {

        try {

            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "No se pudo procesar el token de recuperación.", e
            );
        }
    }
}
