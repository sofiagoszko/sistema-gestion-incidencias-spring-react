package com.api.sgri.controller;

import java.io.IOException;

import java.util.List;


import com.api.sgri.dto.ComentarioCrearRequest;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.ListFullException;
import com.api.sgri.mapper.ArchivoComentarioMapper;

import com.api.sgri.mapper.ComentarioMapper2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.ArchivoDTO;
import com.api.sgri.dto.ComentarioDTO;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.model.ArchivoComentario;
import com.api.sgri.model.Comentario;
import com.api.sgri.response.ResponseFactory;
import com.api.sgri.service.ArchivoComentarioService;
import com.api.sgri.service.ComentarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("api/requerimiento")
public class ComentarioController {

    @Autowired
    private ComentarioService comentarioService;

    @Autowired
    private ComentarioMapper2 comentarioMapper2;

    @Autowired
    private ResponseFactory responseFactory;

    @Autowired
    private ArchivoComentarioService archivoComentarioService;

    @Autowired
    private ArchivoComentarioMapper archivoComentarioMapper;


    @GetMapping("comentario/{id}")
    public ResponseEntity<Object> getComentario(@PathVariable Long id) throws NotFoundException {
        Comentario comentario = comentarioService.getComentarioById(id);
        return responseFactory.ok("Comentario obtenido con éxito", comentarioMapper2.toDTO(comentario));
    }

    @GetMapping("/{id}/comentarios")
    public ResponseEntity<Object> getComentariosByRequerimiento(@PathVariable Long id) {
        List<ComentarioDTO> comentariosDTO = comentarioService.getComentariosByRequerimiento(id).stream()
                .map(comentarioMapper2::toDTO)
                .toList();
        return responseFactory.ok("Comentarios obtenidos con éxito", comentariosDTO);
    }

    @GetMapping("comentario/usuario/{id}")
    public ResponseEntity<Object> getComentariosByUsuarioEmisor(@PathVariable Long id) {
        List<ComentarioDTO> comentariosDTO = comentarioService.getComentariosByUsuarioEmisor(id).stream()
                .map(comentarioMapper2::toDTO)
                .toList();
        return responseFactory.ok("Comentarios obtenidos con éxito", comentariosDTO);
    }

    @PostMapping(value="{id}/comentario", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Object> createComentario(@PathVariable Long id,
                                                   @Valid @RequestPart("datos") ComentarioCrearRequest request,
                                                   @RequestPart(value = "archivos", required = false) List<MultipartFile> archivos)
            throws NotFoundException, ForbiddenException, IOException, BadRequestException, ListFullException {
        Comentario comentario = comentarioService.crearComentario(id, request, archivos);
        return responseFactory.created("Se ha creado el comentario", comentarioMapper2.toDTO(comentario));
    }

    @PostMapping("/comentarios/{id}/adjuntar")
    public ResponseEntity<Object> adjuntarArchivoComentario(@PathVariable Long id, @RequestParam("archivos") List<MultipartFile> archivos)
            throws NotFoundException, ForbiddenException, IOException, BadRequestException, ListFullException {
        List<ArchivoDTO> archivosComentarioDTO = comentarioService.adjuntarArchivoComentario(id, archivos).stream()
                .map(archivoComentarioMapper::toDTO)
                .toList();
        return responseFactory.ok("Archivo adjuntado correctamente", archivosComentarioDTO);
    }

    @GetMapping("/comentarios/{id}/archivos")
    public ResponseEntity<Object> getArchivos(@PathVariable Long id) {
        List<ArchivoDTO> archivosComentarioDTO = archivoComentarioService.getArchivosAdjuntosByComentarioId(id).stream()
                .map(archivoComentarioMapper::toDTO)
                .toList();
        return responseFactory.ok("Archivos obtenidos con éxito", archivosComentarioDTO);
    }

    @GetMapping("/comentarios/{idComentario}/archivos/{idArchivo}")
    public ResponseEntity<Object> getArchivo(@PathVariable Long idComentario, @PathVariable Long idArchivo) throws NotFoundException {
        ArchivoComentario archivoComentario = comentarioService.obtenerArchivoComentario(idComentario, idArchivo);
        return responseFactory.ok("Archivo obtenido con éxito", archivoComentarioMapper.toDTO(archivoComentario));
    }

    @GetMapping("/comentarios/{idComentario}/archivos/{idArchivo}/descarga")
    public ResponseEntity<Resource> descargarArchivo(@PathVariable Long idComentario, @PathVariable Long idArchivo)
            throws NotFoundException {
        return responseFactory.archivo(comentarioService.descargarArchivoComentario(idComentario, idArchivo));
    }

    @DeleteMapping("/comentarios/{idComentario}/archivos/{idArchivo}")
    public ResponseEntity<Object> deleteArchivo(@PathVariable Long idComentario, @PathVariable Long idArchivo)
            throws NotFoundException, ForbiddenException {
        ArchivoComentario archivoComentario = comentarioService.eliminarArchivoComentario(idComentario, idArchivo);
        return responseFactory.ok("Archivo eliminado con éxito", archivoComentarioMapper.toDTO(archivoComentario));
    }

}
