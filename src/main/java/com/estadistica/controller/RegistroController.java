
package com.estadistica.controller;

import java.util.Locale;

import com.estadistica.model.Usuario;
import com.estadistica.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RegistroController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistroController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/registro")
    public String mostrarRegistro() {
        return "registro";
    }

    @PostMapping("/registro")
    public String registrarUsuario(
            @RequestParam String nombre,
            @RequestParam String correo,
            @RequestParam String password,
            @RequestParam String confirmarPassword,
            @RequestParam String semestre,
            @RequestParam(required = false) String programaAcademico,
            @RequestParam(required = false) String telefono,
            Model model) {

        // Limpiar los datos recibidos
        nombre = nombre.trim();
        correo = correo.trim().toLowerCase(Locale.ROOT);
        semestre = semestre == null ? "" : semestre.trim();

        programaAcademico = programaAcademico == null
                ? null : programaAcademico.trim();

        telefono = telefono == null
                ? null : telefono.trim();

        // Validar campos obligatorios
        if (nombre.isBlank() || correo.isBlank()
                || password.isBlank() || semestre.isBlank()) {

            model.addAttribute(
                "error", "Completa todos los campos obligatorios."
            );
            return "registro";
        }

        // Validar correo electrónico
        if (!correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            model.addAttribute(
                "error", "Ingresa un correo electrónico válido."
            );
            return "registro";
        }

        // Validar longitud de la contraseña
        if (password.length() < 8) {
            model.addAttribute(
                "error", "La contraseña debe tener al menos 8 caracteres."
            );
            return "registro";
        }

        // Validar confirmación de contraseña
        if (!password.equals(confirmarPassword)) {
            model.addAttribute(
                "error", "Las contraseñas no coinciden."
            );
            return "registro";
        }

        // Validar semestre permitido
        if (!semestre.matches("([1-9]|10|otro)")) {
            model.addAttribute(
                "error", "Selecciona un semestre válido."
            );
            return "registro";
        }

        // Comprobar si el correo ya está registrado
        if (usuarioRepository.findByCorreoIgnoreCase(correo).isPresent()) {
            model.addAttribute(
                "error", "Este correo ya está registrado."
            );
            return "registro";
        }

        // Crear usuario con rol asignado por el servidor
        Usuario usuario = new Usuario(
            nombre,
            correo,
            passwordEncoder.encode(password),
            "ESTUDIANTE"
        );

        // Guardar los datos académicos y de contacto
        usuario.setSemestre(semestre);

        usuario.setProgramaAcademico(
            programaAcademico == null || programaAcademico.isBlank()
                    ? null : programaAcademico
        );

        usuario.setTelefono(
            telefono == null || telefono.isBlank()
                    ? null : telefono
        );

        // Guardar en MongoDB
        usuarioRepository.save(usuario);

        // Redirigir al inicio de sesión
        return "redirect:/login?registro=exitoso";
    }
}
