package com.estadistica.controller;

import com.estadistica.model.Documento;
import com.estadistica.model.Usuario;
import com.estadistica.repository.UsuarioRepository;
import com.estadistica.service.DocumentoService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;

import org.springframework.data.mongodb.gridfs.GridFsResource;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.multipart.MultipartFile;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

@Controller
public class DocumentoController {

    @Autowired
    private DocumentoService documentoService;
    
    @Autowired
    private UsuarioRepository usuarioRepository;

    // ==========================================
    // CARGAR VISTA DE DOCUMENTOS
    // ==========================================

    private String cargarDocumentos(
            Model model,
            boolean esDocente,
            String titulo,
            String docente,
            String desde,
            String hasta,
            Authentication authentication) {

        List<Documento> documentos = documentoService.listar(
                titulo, docente, desde, hasta
        );

        model.addAttribute("documentos", documentos);
        model.addAttribute("esDocente", esDocente);

        // Obtener ID del docente autenticado
        if (esDocente) {

            Usuario usuario = usuarioRepository
                    .findByCorreo(authentication.getName())
                    .orElseThrow(() ->
                        new RuntimeException("Usuario no encontrado.")
                    );

            model.addAttribute("usuarioId", usuario.getId());
        }

        model.addAttribute("filtroTitulo", titulo);
        model.addAttribute("filtroDocente", docente);
        model.addAttribute("fechaDesde", desde);
        model.addAttribute("fechaHasta", hasta);

        return "documentos";
    }

    // ==========================================
    // DOCENTE: LISTAR DOCUMENTOS
    // ==========================================

    @GetMapping("/docente/documentos")
    public String documentosDocente(
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) String docente,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            Authentication authentication,
            Model model) {

        return cargarDocumentos(
                model, true, titulo, docente, desde, hasta,
                authentication
        );
    }

    // ==========================================
    // ESTUDIANTE: LISTAR DOCUMENTOS
    // ==========================================

    @GetMapping("/dashboard/documentos")
    public String documentosEstudiante(
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) String docente,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            Authentication authentication,
            Model model) {

        return cargarDocumentos(
                model, false, titulo, docente, desde, hasta,
                authentication
        );
    }

    // ==========================================
    // DOCENTE: SUBIR DOCUMENTO PDF
    // ==========================================

    @PostMapping("/docente/documentos/subir")
    public String subir(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam("titulo") String titulo,
            @RequestParam("descripcion") String descripcion,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            String nombre = archivo.getOriginalFilename();

            // Validar archivo PDF
            if (archivo.isEmpty() ||
                nombre == null ||
                !nombre.toLowerCase(Locale.ROOT).endsWith(".pdf") ||
                !"application/pdf".equals(archivo.getContentType())) {

                redirectAttributes.addFlashAttribute(
                    "error",
                    "Seleccione un archivo PDF válido."
                );

                return "redirect:/docente/documentos";
            }

            // Validar título
            if (titulo == null || titulo.isBlank()) {

                redirectAttributes.addFlashAttribute(
                    "error",
                    "El título es obligatorio."
                );

                return "redirect:/docente/documentos";
            }

            // Obtener correo del usuario autenticado
            String correoDocente = authentication.getName();

            // El servicio busca al usuario en MongoDB
            // y obtiene su nombre completo.
            documentoService.guardar(
                    archivo,
                    titulo.trim(),
                    descripcion,
                    correoDocente
            );

            redirectAttributes.addFlashAttribute(
                "mensaje",
                "Documento subido correctamente."
            );

        } catch (Exception e) {

            e.printStackTrace();

            redirectAttributes.addFlashAttribute(
                "error",
                "Ocurrió un error al subir el documento."
            );
        }

        return "redirect:/docente/documentos";
    }

    // ==========================================
    // VISUALIZAR PDF
    // ==========================================

    @GetMapping({
        "/docente/documentos/visualizar/{id}",
        "/dashboard/documentos/visualizar/{id}"
    })
    public ResponseEntity<Resource> visualizar(
            @PathVariable String id) {

        try {

            GridFsResource recurso =
                    documentoService.obtenerPDF(id);

            if (recurso == null || !recurso.exists()) {

                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"documento.pdf\""
                    )
                    .body(recurso);

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.notFound().build();
        }
    }

    // ==========================================
    // DOCENTE: FORMULARIO DE EDICIÓN
    // ==========================================

    @GetMapping("/docente/documentos/editar/{id}")
    public String formularioEditar(
            @PathVariable String id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        Documento documento = documentoService.obtenerParaEditar(
                id,
                authentication.getName()
        );

        if (documento == null) {

            redirectAttributes.addFlashAttribute(
                "error",
                "No tiene permiso para editar este documento o no existe."
            );

            return "redirect:/docente/documentos";
        }

        model.addAttribute("documento", documento);

        return "editar-documento";
    }

    // ==========================================
    // DOCENTE: GUARDAR EDICIÓN
    // ==========================================

    @PostMapping("/docente/documentos/editar/{id}")
    public String editar(
            @PathVariable String id,
            @RequestParam("titulo") String titulo,
            @RequestParam("descripcion") String descripcion,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (titulo == null || titulo.isBlank()) {

            redirectAttributes.addFlashAttribute(
                "error",
                "El título es obligatorio."
            );

            return "redirect:/docente/documentos/editar/" + id;
        }

        Documento actualizado = documentoService.editar(
                id,
                titulo.trim(),
                descripcion,
                authentication.getName()
        );

        if (actualizado == null) {

            redirectAttributes.addFlashAttribute(
                "error",
                "No tiene permiso para editar este documento o no existe."
            );

            return "redirect:/docente/documentos";
        }

        redirectAttributes.addFlashAttribute(
            "mensaje",
            "Documento actualizado correctamente."
        );

        return "redirect:/docente/documentos";
    }

    // ==========================================
    // DOCENTE: ELIMINAR DOCUMENTO
    // ==========================================

    @PostMapping("/docente/documentos/eliminar/{id}")
    public String eliminar(
            @PathVariable String id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            boolean eliminado = documentoService.eliminar(
                    id,
                    authentication.getName()
            );

            if (eliminado) {

                redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Documento eliminado correctamente."
                );

            } else {

                redirectAttributes.addFlashAttribute(
                    "error",
                    "No tiene permiso para eliminar este documento o no existe."
                );
            }

        } catch (Exception e) {

            e.printStackTrace();

            redirectAttributes.addFlashAttribute(
                "error",
                "Ocurrió un error al eliminar el documento."
            );
        }

        return "redirect:/docente/documentos";
    }
}
