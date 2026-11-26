package com.estadistica.service;

import com.estadistica.model.Documento;
import com.estadistica.model.Usuario;
import com.estadistica.repository.DocumentoRepository;
import com.estadistica.repository.UsuarioRepository;
import com.mongodb.client.gridfs.model.GridFSFile;

import org.bson.types.ObjectId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import org.springframework.data.mongodb.gridfs.GridFsOperations;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class DocumentoService {

    @Autowired
    private GridFsTemplate gridFsTemplate;

    @Autowired
    private GridFsOperations gridFsOperations;

    @Autowired
    private DocumentoRepository documentoRepository;

    @Autowired
    private MongoTemplate mongoTemplate;
    
    @Autowired
    private UsuarioRepository usuarioRepository;

    // ==========================================
    // GUARDAR DOCUMENTO
    // ==========================================

    public Documento guardar(
            MultipartFile archivo,
            String titulo,
            String descripcion,
            String correoDocente) throws IOException {

        // Buscar al docente en MongoDB
        Usuario usuario = usuarioRepository
                .findByCorreo(correoDocente)
                .orElseThrow(() ->
                    new RuntimeException("No se encontró el docente.")
                );

        ObjectId gridId = gridFsTemplate.store(
                archivo.getInputStream(),
                archivo.getOriginalFilename(),
                "application/pdf"
        );

        try {

            Documento documento = new Documento();

            documento.setNombre(archivo.getOriginalFilename());
            documento.setTitulo(titulo);
            documento.setDescripcion(descripcion);
            documento.setDocente(usuario.getNombre());
            documento.setDocenteId(usuario.getId());

            // Guardar el nombre en lugar del correo
            documento.setDocente(usuario.getNombre());

            documento.setTipo("application/pdf");
            documento.setGridFsId(gridId.toHexString());
            documento.setFechaSubida(new Date());

            return documentoRepository.save(documento);

        } catch (RuntimeException e) {

            gridFsTemplate.delete(
                Query.query(
                    Criteria.where("_id").is(gridId)
                )
            );

            throw e;
        }
    }

    // ==========================================
    // LISTAR DOCUMENTOS CON FILTROS
    // ==========================================

    public List<Documento> listar(
            String titulo,
            String docente,
            String desde,
            String hasta) {

        List<Criteria> criterios = new ArrayList<>();

        if (titulo != null && !titulo.trim().isEmpty()) {

            criterios.add(
                Criteria.where("titulo")
                    .regex(java.util.regex.Pattern.quote(titulo.trim()), "i")
            );
        }

        if (docente != null && !docente.trim().isEmpty()) {

            criterios.add(
                Criteria.where("docente")
                    .regex(java.util.regex.Pattern.quote(docente.trim()), "i")
            );
        }

        if (desde != null && !desde.isBlank()) {

            LocalDate fechaDesde = LocalDate.parse(desde);

            Date inicio = Date.from(
                fechaDesde.atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
            );

            criterios.add(
                Criteria.where("fechaSubida").gte(inicio)
            );
        }

        if (hasta != null && !hasta.isBlank()) {

            LocalDate fechaHasta = LocalDate.parse(hasta).plusDays(1);

            Date fin = Date.from(
                fechaHasta.atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
            );

            criterios.add(
                Criteria.where("fechaSubida").lt(fin)
            );
        }

        Query query = new Query();

        if (!criterios.isEmpty()) {

            query.addCriteria(
                new Criteria().andOperator(
                    criterios.toArray(new Criteria[0])
                )
            );
        }

        query.with(
            org.springframework.data.domain.Sort
                .by(org.springframework.data.domain.Sort.Direction.DESC,
                    "fechaSubida")
        );

        return mongoTemplate.find(query, Documento.class);
    }

    // ==========================================
    // OBTENER DOCUMENTO POR ID
    // ==========================================

    public Documento obtenerPorId(String id) {

        return documentoRepository.findById(id)
                .orElse(null);
    }

    // ==========================================
    // EDITAR INFORMACIÓN
    // ==========================================

    public Documento editar(
            String id,
            String titulo,
            String descripcion) {

        Documento documento = obtenerPorId(id);

        if (documento == null) {
            return null;
        }

        documento.setTitulo(titulo);
        documento.setDescripcion(descripcion);

        return documentoRepository.save(documento);
    }

    // ==========================================
    // ELIMINAR DOCUMENTO
    // ==========================================

    public void eliminar(String id) {

        Documento documento = obtenerPorId(id);

        if (documento == null) {
            throw new IllegalArgumentException(
                "El documento no existe."
            );
        }

        if (ObjectId.isValid(documento.getGridFsId())) {

            gridFsTemplate.delete(
                Query.query(
                    Criteria.where("_id").is(
                        new ObjectId(documento.getGridFsId())
                    )
                )
            );
        }

        documentoRepository.delete(documento);
    }

    // ==========================================
    // OBTENER PDF DESDE GRIDFS
    // ==========================================

    public GridFsResource obtenerPDF(String id) {

        if (!ObjectId.isValid(id)) {
            return null;
        }

        GridFSFile archivo = gridFsTemplate.findOne(
            Query.query(
                Criteria.where("_id").is(new ObjectId(id))
            )
        );

        if (archivo == null) {
            return null;
        }

        return gridFsOperations.getResource(archivo);
    }
    
	 // ==========================================
	 // VERIFICAR QUE EL DOCUMENTO PERTENEZCA AL DOCENTE
	 // ==========================================
	
	 private Documento obtenerDocumentoPropio(
	         String id,
	         String correoDocente) {
	
	     Usuario usuario = usuarioRepository
	             .findByCorreo(correoDocente)
	             .orElseThrow(() ->
	                 new RuntimeException("Usuario no encontrado.")
	             );
	
	     Documento documento = obtenerPorId(id);
	
	     if (documento == null) {
	         return null;
	     }
	
	     // Comprobar que sea el propietario
	     if (documento.getDocenteId() == null ||
	         !documento.getDocenteId().equals(usuario.getId())) {
	
	         return null;
	     }
	
	     return documento;
	 }
	
	 // ==========================================
	 // OBTENER DOCUMENTO PROPIO PARA EDITAR
	 // ==========================================
	
	 public Documento obtenerParaEditar(
	         String id,
	         String correoDocente) {
	
	     return obtenerDocumentoPropio(id, correoDocente);
	 }
	
	 // ==========================================
	 // EDITAR DOCUMENTO PROPIO
	 // ==========================================
	
	 public Documento editar(
	         String id,
	         String titulo,
	         String descripcion,
	         String correoDocente) {
	
	     Documento documento = obtenerDocumentoPropio(
	             id, correoDocente
	     );
	
	     if (documento == null) {
	         return null;
	     }
	
	     documento.setTitulo(titulo);
	     documento.setDescripcion(descripcion);
	
	     return documentoRepository.save(documento);
	 }
	
	 // ==========================================
	 // ELIMINAR DOCUMENTO PROPIO
	 // ==========================================
	
	 public boolean eliminar(
	         String id,
	         String correoDocente) {
	
	     Documento documento = obtenerDocumentoPropio(
	             id, correoDocente
	     );
	
	     if (documento == null) {
	         return false;
	     }
	
	     // Eliminar PDF de GridFS
	     if (ObjectId.isValid(documento.getGridFsId())) {
	
	         gridFsTemplate.delete(
	             Query.query(
	                 Criteria.where("_id").is(
	                     new ObjectId(documento.getGridFsId())
	                 )
	             )
	         );
	     }
	
	     // Eliminar registro de documentos
	     documentoRepository.delete(documento);
	
	     return true;
	 }
}
