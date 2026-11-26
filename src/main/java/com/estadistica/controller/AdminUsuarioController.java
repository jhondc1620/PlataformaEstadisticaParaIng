
package com.estadistica.controller;
import com.estadistica.model.Grupo;
import com.estadistica.repository.GrupoRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.estadistica.model.Usuario;
import com.estadistica.repository.UsuarioRepository;

@Controller
@RequestMapping("/admin")
public class AdminUsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final GrupoRepository grupoRepository;
    public AdminUsuarioController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            GrupoRepository grupoRepository) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.grupoRepository = grupoRepository;
    }

    // =========================
    // LISTAR DOCENTES
    // =========================

    @GetMapping("/docentes")
    public String listarDocentes(Model model) {
        return listarUsuariosPorRol("DOCENTE", "Docentes", model);
    }

    // =========================
    // LISTAR ESTUDIANTES
    // =========================

    @GetMapping("/estudiantes")
    public String listarEstudiantes(Model model) {
        return listarUsuariosPorRol("ESTUDIANTE", "Estudiantes", model);
    }

    private String listarUsuariosPorRol(
            String rol, String titulo, Model model) {

        List<Usuario> usuarios =
                usuarioRepository.findByRolIgnoreCase(rol);

        model.addAttribute("usuarios", usuarios);
        model.addAttribute("rol", rol);
        model.addAttribute("titulo", titulo);

        return "admin/usuarios";
    }

    // =========================
    // FORMULARIO NUEVO DOCENTE
    // =========================

    @GetMapping("/docentes/nuevo")
    public String nuevoDocente(Model model) {
        prepararFormulario(model, new Usuario(), "DOCENTE", false);
        return "admin/formulario-usuario";
    }

    // =========================
    // GUARDAR DOCENTE
    // =========================

    @PostMapping("/docentes/guardar")
    public String guardarDocente(
            @ModelAttribute Usuario usuario,
            @RequestParam String confirmarPassword,
            RedirectAttributes redirect) {

        return crearUsuario(
                usuario,
                confirmarPassword,
                "DOCENTE",
                redirect);
    }

    // =========================
    // FORMULARIO NUEVO ESTUDIANTE
    // =========================

    @GetMapping("/estudiantes/nuevo")
    public String nuevoEstudiante(Model model) {
        prepararFormulario(model, new Usuario(), "ESTUDIANTE", false);
        return "admin/formulario-usuario";
    }

    // =========================
    // GUARDAR ESTUDIANTE
    // =========================

    @PostMapping("/estudiantes/guardar")
    public String guardarEstudiante(
            @ModelAttribute Usuario usuario,
            @RequestParam String confirmarPassword,
            RedirectAttributes redirect) {

        return crearUsuario(
                usuario,
                confirmarPassword,
                "ESTUDIANTE",
                redirect);
    }

    // =========================
    // MÉTODO GENERAL DE CREACIÓN
    // =========================

    private String crearUsuario(
            Usuario usuario,
            String confirmarPassword,
            String rol,
            RedirectAttributes redirect) {

        String correo = usuario.getCorreo() == null
                ? ""
                : usuario.getCorreo().trim();

        if (correo.isBlank()) {
            redirect.addFlashAttribute(
                    "error", "El correo es obligatorio.");
            return redireccionarLista(rol);
        }

        if (usuarioRepository.findByCorreoIgnoreCase(correo).isPresent()) {
            redirect.addFlashAttribute(
                    "error", "Ya existe una cuenta con ese correo.");
            return redireccionarLista(rol);
        }

        if (usuario.getPassword() == null
                || usuario.getPassword().isBlank()) {
            redirect.addFlashAttribute(
                    "error", "La contraseña es obligatoria.");
            return redireccionarLista(rol);
        }

        if (!usuario.getPassword().equals(confirmarPassword)) {
            redirect.addFlashAttribute(
                    "error", "Las contraseñas no coinciden.");
            return redireccionarLista(rol);
        }

        usuario.setCorreo(correo);
        usuario.setRol(rol);
        usuario.setPassword(
                passwordEncoder.encode(usuario.getPassword()));
        usuario.setActivo(true);

        usuarioRepository.save(usuario);

        redirect.addFlashAttribute(
                "mensaje",
                rol.equals("DOCENTE")
                        ? "Docente creado correctamente."
                        : "Estudiante creado correctamente.");

        return redireccionarLista(rol);
    }

    // =========================
    // EDITAR DOCENTE
    // =========================

    @GetMapping("/docentes/editar/{id}")
    public String editarDocente(
            @PathVariable String id, Model model,
            RedirectAttributes redirect) {

        return mostrarEdicion(id, "DOCENTE", model, redirect);
    }

    // =========================
    // EDITAR ESTUDIANTE
    // =========================

    @GetMapping("/estudiantes/editar/{id}")
    public String editarEstudiante(
            @PathVariable String id, Model model,
            RedirectAttributes redirect) {

        return mostrarEdicion(id, "ESTUDIANTE", model, redirect);
    }

    private String mostrarEdicion(
            String id, String rol, Model model,
            RedirectAttributes redirect) {

        Optional<Usuario> resultado = usuarioRepository.findById(id);

        if (resultado.isEmpty()
                || !rol.equalsIgnoreCase(resultado.get().getRol())) {

            redirect.addFlashAttribute(
                    "error", "No se encontró el usuario solicitado.");
            return redireccionarLista(rol);
        }

        prepararFormulario(model, resultado.get(), rol, true);
        return "admin/formulario-usuario";
    }

    // =========================
    // ACTUALIZAR DOCENTE
    // =========================

    @PostMapping("/docentes/actualizar/{id}")
    public String actualizarDocente(
            @PathVariable String id,
            @ModelAttribute Usuario datos,
            RedirectAttributes redirect) {

        return actualizarUsuario(id, datos, "DOCENTE", redirect);
    }

    // =========================
    // ACTUALIZAR ESTUDIANTE
    // =========================

    @PostMapping("/estudiantes/actualizar/{id}")
    public String actualizarEstudiante(
            @PathVariable String id,
            @ModelAttribute Usuario datos,
            RedirectAttributes redirect) {

        return actualizarUsuario(id, datos, "ESTUDIANTE", redirect);
    }

    private String actualizarUsuario(
            String id, Usuario datos, String rol,
            RedirectAttributes redirect) {

        Optional<Usuario> resultado = usuarioRepository.findById(id);

        if (resultado.isEmpty()
                || !rol.equalsIgnoreCase(resultado.get().getRol())) {

            redirect.addFlashAttribute(
                    "error", "No se encontró el usuario solicitado.");
            return redireccionarLista(rol);
        }

        Usuario existente = resultado.get();

        String correo = datos.getCorreo() == null
                ? ""
                : datos.getCorreo().trim();

        if (correo.isBlank()) {
            redirect.addFlashAttribute(
                    "error", "El correo es obligatorio.");
            return redireccionarEdicion(rol, id);
        }

        Optional<Usuario> usuarioConCorreo =
                usuarioRepository.findByCorreoIgnoreCase(correo);

        if (usuarioConCorreo.isPresent()
                && !usuarioConCorreo.get().getId().equals(id)) {

            redirect.addFlashAttribute(
                    "error", "Ese correo ya está registrado.");
            return redireccionarEdicion(rol, id);
        }

        existente.setNombre(datos.getNombre());
        existente.setCorreo(correo);
        existente.setTelefono(datos.getTelefono());

        if ("ESTUDIANTE".equals(rol)) {
            existente.setSemestre(datos.getSemestre());
            existente.setProgramaAcademico(
                    datos.getProgramaAcademico());
        }

        // Solo cambia la contraseña si se escribió una nueva.
        if (datos.getPassword() != null
                && !datos.getPassword().isBlank()) {

            existente.setPassword(
                    passwordEncoder.encode(datos.getPassword()));
        }

        // El rol y el estado no se reciben del formulario.
        usuarioRepository.save(existente);

        redirect.addFlashAttribute(
                "mensaje", "Información actualizada correctamente.");

        return redireccionarLista(rol);
    }

    // =========================
    // ACTIVAR / DESACTIVAR DOCENTE
    // =========================

    @PostMapping("/docentes/estado/{id}")
    public String cambiarEstadoDocente(
            @PathVariable String id,
            RedirectAttributes redirect) {

        return cambiarEstado(id, "DOCENTE", redirect);
    }

    // =========================
    // ACTIVAR / DESACTIVAR ESTUDIANTE
    // =========================

    @PostMapping("/estudiantes/estado/{id}")
    public String cambiarEstadoEstudiante(
            @PathVariable String id,
            RedirectAttributes redirect) {

        return cambiarEstado(id, "ESTUDIANTE", redirect);
    }

    private String cambiarEstado(
            String id, String rol,
            RedirectAttributes redirect) {

        Optional<Usuario> resultado = usuarioRepository.findById(id);

        if (resultado.isEmpty()
                || !rol.equalsIgnoreCase(resultado.get().getRol())) {

            redirect.addFlashAttribute(
                    "error", "No se encontró el usuario solicitado.");
            return redireccionarLista(rol);
        }

        Usuario usuario = resultado.get();

        usuario.setActivo(!usuario.estaActivo());
        usuarioRepository.save(usuario);

        redirect.addFlashAttribute(
                "mensaje",
                usuario.estaActivo()
                        ? "Cuenta activada correctamente."
                        : "Cuenta desactivada correctamente.");

        return redireccionarLista(rol);
    }

    // =========================
    // UTILIDADES
    // =========================

    private void prepararFormulario(
            Model model, Usuario usuario,
            String rol, boolean edicion) {

        model.addAttribute("usuario", usuario);
        model.addAttribute("rol", rol);
        model.addAttribute("edicion", edicion);
        model.addAttribute(
                "titulo",
                edicion ? "Editar " + rol.toLowerCase()
                        : "Crear " + rol.toLowerCase());
    }

    private String redireccionarLista(String rol) {
        return "redirect:" + (
                "DOCENTE".equals(rol)
                        ? "/admin/docentes"
                        : "/admin/estudiantes");
    }

    private String redireccionarEdicion(String rol, String id) {
        return "redirect:" + (
                "DOCENTE".equals(rol)
                        ? "/admin/docentes/editar/"
                        : "/admin/estudiantes/editar/"
                ) + id;
    }

    // =========================================
    // ASIGNAR Y ADMINISTRAR GRUPOS DE DOCENTES
    // =========================================

    // Mostrar la página de asignación de grupos
    @GetMapping("/docentes/{id}/grupos")
    public String mostrarGruposDocente(
            @PathVariable String id,
            Model model,
            RedirectAttributes redirect) {

        Optional<Usuario> resultado = usuarioRepository.findById(id);

        if (resultado.isEmpty()
                || !"DOCENTE".equalsIgnoreCase(resultado.get().getRol())) {

            redirect.addFlashAttribute(
                    "error", "No se encontró el docente solicitado.");

            return "redirect:/admin/docentes";
        }

        Usuario docente = resultado.get();

        // Compatibilidad con docentes creados anteriormente
        if (docente.getGruposAsignados() == null) {
            docente.setGruposAsignados(new ArrayList<>());
            docente = usuarioRepository.save(docente);
        }

        model.addAttribute("docente", docente);
        model.addAttribute("grupos", docente.getGruposAsignados());
        model.addAttribute(
                "totalGrupos", docente.getGruposAsignados().size());

        return "admin/asignar-grupos";
    }

    // Agregar un grupo individual al docente
    @PostMapping("/docentes/{id}/grupos")
    public String agregarGrupoDocente(
            @PathVariable String id,
            @RequestParam String codigoGrupo,
            RedirectAttributes redirect) {

        Optional<Usuario> resultado = usuarioRepository.findById(id);

        if (resultado.isEmpty()
                || !"DOCENTE".equalsIgnoreCase(resultado.get().getRol())) {

            redirect.addFlashAttribute(
                    "error", "No se encontró el docente solicitado.");

            return "redirect:/admin/docentes";
        }

        Usuario docente = resultado.get();

        // Normalizar el código
        String codigo = codigoGrupo == null
                ? ""
                : codigoGrupo.trim().toUpperCase(Locale.ROOT);

        // Validar formato: una letra, guion y tres números
        if (!codigo.matches("^[A-Z]-\\d{3}$")) {

            redirect.addFlashAttribute(
                    "error",
                    "Código inválido. Utiliza el formato B-191.");

            return "redirect:/admin/docentes/"
                    + id + "/grupos";
        }

        // Inicializar lista si el docente es antiguo
        if (docente.getGruposAsignados() == null) {
            docente.setGruposAsignados(new ArrayList<>());
        }

        // Evitar duplicados dentro del mismo docente
        if (docente.getGruposAsignados().contains(codigo)) {

            redirect.addFlashAttribute(
                    "error",
                    "Este docente ya tiene asignado el grupo " + codigo + ".");

            return "redirect:/admin/docentes/"
                    + id + "/grupos";
        }

        // Agregar y guardar en MongoDB
		     // Asignar el código al docente
		        docente.getGruposAsignados().add(codigo);
		        usuarioRepository.save(docente);
		
		        // Crear el documento del grupo si todavía no existe
		        Optional<Grupo> grupoExistente =
		                grupoRepository.findByDocenteIdAndCodigo(
		                        docente.getId(), codigo);
		
		        if (grupoExistente.isEmpty()) {
		
		            Grupo nuevoGrupo = new Grupo();
		
		            nuevoGrupo.setCodigo(codigo);
		            nuevoGrupo.setDocenteId(docente.getId());
		
		            // Crear los tres módulos inicialmente bloqueados
		            nuevoGrupo.inicializarModulos();
		
		            grupoRepository.save(nuevoGrupo);
		        }

        redirect.addFlashAttribute(
                "mensaje",
                "El grupo " + codigo + " fue asignado correctamente.");

        return "redirect:/admin/docentes/"
                + id + "/grupos";
    }

    // Retirar un grupo del docente
    @PostMapping("/docentes/{id}/grupos/eliminar")
    public String eliminarGrupoDocente(
            @PathVariable String id,
            @RequestParam String codigoGrupo,
            RedirectAttributes redirect) {

        Optional<Usuario> resultado = usuarioRepository.findById(id);

        if (resultado.isEmpty()
                || !"DOCENTE".equalsIgnoreCase(resultado.get().getRol())) {

            redirect.addFlashAttribute(
                    "error", "No se encontró el docente solicitado.");

            return "redirect:/admin/docentes";
        }

        Usuario docente = resultado.get();

        if (docente.getGruposAsignados() == null) {
            docente.setGruposAsignados(new ArrayList<>());
        }

        String codigo = codigoGrupo == null
                ? ""
                : codigoGrupo.trim().toUpperCase(Locale.ROOT);

        // Retirar únicamente el grupo seleccionado
        boolean eliminado =
                docente.getGruposAsignados().remove(codigo);

        if (eliminado) {

            usuarioRepository.save(docente);

            redirect.addFlashAttribute(
                    "mensaje",
                    "El grupo " + codigo + " fue retirado correctamente.");

        } else {

            redirect.addFlashAttribute(
                    "error",
                    "No se encontró ese grupo en el docente.");
        }

        return "redirect:/admin/docentes/"
                + id + "/grupos";
    }

}
