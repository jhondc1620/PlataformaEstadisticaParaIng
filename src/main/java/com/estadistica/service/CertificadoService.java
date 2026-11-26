
package com.estadistica.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.estadistica.model.Grupo;
import com.estadistica.model.ProgresoTema;
import com.estadistica.repository.GrupoRepository;
import com.estadistica.repository.ProgresoTemaRepository;
import java.time.LocalDateTime;

import com.estadistica.model.Certificado;
import com.estadistica.model.Usuario;
import com.estadistica.repository.CertificadoRepository;
import com.estadistica.repository.UsuarioRepository;

@Service
public class CertificadoService {

    private static final int SESIONES_POR_TEMA = 10;
    private final CertificadoRepository certificadoRepository;

    private final UsuarioRepository usuarioRepository;

    private final GrupoRepository grupoRepository;
    private final ProgresoTemaRepository progresoTemaRepository;

    public CertificadoService(
            GrupoRepository grupoRepository,
            ProgresoTemaRepository progresoTemaRepository,
            CertificadoRepository certificadoRepository,
            UsuarioRepository usuarioRepository) {

        this.grupoRepository = grupoRepository;
        this.progresoTemaRepository = progresoTemaRepository;
        this.certificadoRepository = certificadoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Identificador de configuración y de progreso por separado.
    private record TemaCurso(
            String idConfiguracion,
            String progresoId,
            String nombre
    ) {}

    private static final List<List<TemaCurso>> CATALOGO = List.of(

        // MÓDULO 1
        List.of(
            new TemaCurso("diagrama-puntos", "diagrama-puntos",
                    "Diagrama de puntos"),

            new TemaCurso("tallos-hojas", "diagrama-tallos-hojas",
                    "Diagrama de tallos y hojas"),

            new TemaCurso("histograma", "histograma",
                    "Histograma")
        ),

        // MÓDULO 2
        List.of(
            new TemaCurso("media", "media-aritmetica",
                    "Media aritmética"),

            new TemaCurso("moda", "moda", "Moda"),

            new TemaCurso("mediana", "mediana", "Mediana"),

            new TemaCurso("media-geometrica", "media-geometrica",
                    "Media geométrica"),

            new TemaCurso("cuartiles", "cuartiles", "Cuartiles"),

            new TemaCurso("percentiles", "percentiles", "Percentiles"),

            new TemaCurso("varianza", "varianza", "Varianza"),

            new TemaCurso("desviacion-estandar", "desviacion-estandar",
                    "Desviación estándar"),

            new TemaCurso("coeficiente-variacion", "coeficiente-variacion",
                    "Coeficiente de variación"),

            new TemaCurso("boxplot", "boxplot",
                    "Diagrama de caja y bigotes")
        ),

        // MÓDULO 3
        List.of(
            new TemaCurso("combinaciones", "combinaciones",
                    "Combinaciones"),

            new TemaCurso("permutaciones", "permutaciones",
                    "Permutaciones"),

            new TemaCurso("variaciones", "variaciones",
                    "Variaciones"),

            new TemaCurso("regla-suma", "regla-suma",
                    "Regla de la suma"),

            new TemaCurso("regla-producto", "regla-producto",
                    "Regla del producto"),

            new TemaCurso("regla-laplace", "regla-laplace",
                    "Regla de Laplace"),

            new TemaCurso("teoria-conjuntos", "teoria-conjuntos",
                    "Teoría de conjuntos")
        )
    );

    /**
     * Devuelve los requisitos pendientes.
     * Una lista vacía significa que puede certificarse.
     */
    public List<String> validarElegibilidad(
            String estudianteId,
            String grupoId) {

        List<String> pendientes = new ArrayList<>();

        if (estudianteId == null || estudianteId.isBlank()
                || grupoId == null || grupoId.isBlank()) {

            pendientes.add("No se identificó al estudiante o al grupo.");
            return pendientes;
        }

        Grupo grupo = grupoRepository.findById(grupoId)
                .orElse(null);

        if (grupo == null) {
            pendientes.add("El grupo no existe.");
            return pendientes;
        }

        // Comprobar pertenencia actual.
        if (grupo.getEstudiantesIds() == null
                || !grupo.getEstudiantesIds().contains(estudianteId)) {

            pendientes.add(
                    "El estudiante no pertenece actualmente a este grupo."
            );
            return pendientes;
        }

        // Consultar exclusivamente el progreso de este grupo.
        List<ProgresoTema> progresos =
                progresoTemaRepository.findAllByUsuarioIdAndGrupoId(
                        estudianteId,
                        grupoId
                );

        for (int numeroModulo = 1; numeroModulo <= 3; numeroModulo++) {

            Grupo.ConfiguracionModulo modulo =
                    grupo.obtenerModulo(numeroModulo);

            if (modulo == null || !modulo.isHabilitado()) {
                pendientes.add(
                        "El módulo " + numeroModulo + " no está habilitado."
                );
                continue;
            }

            List<String> temasHabilitados =
                    modulo.getTemasHabilitados() == null
                            ? List.of()
                            : modulo.getTemasHabilitados();

            for (TemaCurso tema : CATALOGO.get(numeroModulo - 1)) {

                // Comprobar habilitación con el ID de configuración.
                if (!temasHabilitados.contains(tema.idConfiguracion())) {
                    pendientes.add(
                            tema.nombre() + ": el docente todavía no lo ha habilitado."
                    );
                    continue;
                }

                // Buscar con el ID utilizado realmente en ProgresoTema.
                ProgresoTema progreso = progresos.stream()
                        .filter(p -> tema.progresoId().equals(p.getTema()))
                        .findFirst()
                        .orElse(null);

                if (progreso == null) {
                    pendientes.add(
                            tema.nombre() + ": todavía no tiene progreso registrado."
                    );
                    continue;
                }

                Set<String> sesiones = new HashSet<>();

                if (progreso.getCompletadas() != null) {
                    progreso.getCompletadas().stream()
                            .filter(s -> s != null && !s.isBlank())
                            .forEach(sesiones::add);
                }

                if (sesiones.size() < SESIONES_POR_TEMA) {
                    pendientes.add(
                            tema.nombre() + ": faltan "
                            + (SESIONES_POR_TEMA - sesiones.size())
                            + " sesiones."
                    );
                }
            }
        }

        return pendientes;
    }

    public boolean puedeObtenerCertificado(
            String estudianteId,
            String grupoId) {

        return validarElegibilidad(estudianteId, grupoId).isEmpty();
    }
		
		public Certificado emitirCertificado(
		        String estudianteId,
		        String grupoId) {
		
		    // Primero validar que el estudiante siga perteneciendo
		    // al grupo y haya completado todos los módulos.
		    List<String> pendientes =
		            validarElegibilidad(estudianteId, grupoId);
		
		    if (!pendientes.isEmpty()) {
		        throw new IllegalStateException(
		                "No puedes obtener el certificado todavía. "
		                + String.join(" ", pendientes)
		        );
		    }
		
		    // Evitar generar certificados duplicados.
		    var existente = certificadoRepository
		            .findByEstudianteIdAndGrupoId(estudianteId, grupoId);
		
		    if (existente.isPresent()) {
		        return existente.get();
		    }
		
		    Grupo grupo = grupoRepository.findById(grupoId)
		            .orElseThrow(() ->
		                    new IllegalStateException("El grupo no existe."));
		
		    Usuario estudiante = usuarioRepository.findById(estudianteId)
		            .orElseThrow(() ->
		                    new IllegalStateException("El estudiante no existe."));
		
		    Usuario docente = usuarioRepository.findById(grupo.getDocenteId())
		            .orElseThrow(() ->
		                    new IllegalStateException(
		                            "No se encontró al docente del grupo."));
		
		    Certificado certificado = new Certificado();
		
		    certificado.setEstudianteId(estudiante.getId());
		    certificado.setEstudianteNombre(estudiante.getNombre());
		    certificado.setEstudianteCorreo(estudiante.getCorreo());
		
		    certificado.setGrupoId(grupo.getId());
		    certificado.setCodigoGrupo(grupo.getCodigo());
		
		    certificado.setDocenteId(docente.getId());
		    certificado.setDocenteNombre(docente.getNombre());
		    certificado.setDocenteCorreo(docente.getCorreo());
		
		    certificado.setNombreCurso("Estadística para Ingenieros");
		
		    certificado.setModulosCompletados(List.of(
		            "Estadística descriptiva",
		            "Medidas descriptivas",
		            "Fundamentos de probabilidad"
		    ));
		
		    certificado.setPorcentajeFinal(100);
		    certificado.setFechaEmision(LocalDateTime.now());
		
		    return certificadoRepository.save(certificado);
		}
		

		// Consultar todos los certificados históricos del estudiante.
		public List<Certificado> listarCertificadosEstudiante(
		        String estudianteId) {

		    return certificadoRepository
		            .findAllByEstudianteIdOrderByFechaEmisionDesc(estudianteId);
		}

		// Obtener un certificado comprobando que pertenece al estudiante.
		public Certificado obtenerCertificadoEstudiante(
		        String certificadoId,
		        String estudianteId) {

		    Certificado certificado = certificadoRepository.findById(certificadoId)
		            .orElseThrow(() ->
		                    new IllegalStateException("El certificado no existe."));

		    if (!certificado.getEstudianteId().equals(estudianteId)) {
		        throw new IllegalStateException(
		                "No tienes permiso para consultar este certificado.");
		    }

		    return certificado;
		}


}
