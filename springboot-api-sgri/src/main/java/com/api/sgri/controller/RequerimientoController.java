package com.api.sgri.controller;

import java.io.IOException;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.ArchivoDTO;
import com.api.sgri.dto.FiltroRequerimientos;
import com.api.sgri.dto.RequerimientoActualizarRequest;
import com.api.sgri.dto.RequerimientoCrearRequest;
import com.api.sgri.dto.RequerimientoDTO;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.ListFullException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.mapper.ArchivoAdjuntoMapper;
import com.api.sgri.mapper.RequerimientoMapper;
import com.api.sgri.model.ArchivoAdjunto;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.response.ResponseFactory;
import com.api.sgri.service.ArchivoAdjuntoService;
import com.api.sgri.service.RequerimientoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Requerimientos")
@RestController
@RequestMapping("api/requerimiento")
public class RequerimientoController {

    @Autowired
    private RequerimientoService requerimientoService;

    @Autowired
    private ResponseFactory responseFactory;

    @Autowired
    private RequerimientoMapper requerimientoMapper;

    @Autowired
    private ArchivoAdjuntoService archivoAdjuntoService;

    @Autowired
    private ArchivoAdjuntoMapper archivoAdjuntoMapper;

    @GetMapping("/requerimientos")
    @Operation(summary = "Lista requerimientos con filtros y paginación")
    public ResponseEntity<Object> getRequerimientos(@ParameterObject @Valid FiltroRequerimientos filtro, @ParameterObject Pageable pageable)
            throws BadRequestException {
        return responseFactory.ok("Requerimientos obtenidos con éxito", requerimientoService.buscarRequerimientos(filtro, pageable));
    }

    @GetMapping("/resumen")
    @Operation(summary = "Cuenta las solicitudes y asignaciones del usuario autenticado")
    public ResponseEntity<Object> getResumen() {
        return responseFactory.ok("Resumen obtenido con éxito", requerimientoService.obtenerResumen());
    }

    @GetMapping("/requerimientos/{id}")
    @Operation(summary = "Obtiene un requerimiento")
    public ResponseEntity<Object> getRequerimiento(@PathVariable Long id) throws NotFoundException {
        Requerimiento requerimiento = requerimientoService.obtenerRequerimientoPorId(id);
        return responseFactory.ok("Requerimiento obtenido con éxito", requerimientoMapper.toDTO(requerimiento));
    }

    @PutMapping("/requerimientos/{id}")
    @Operation(summary = "Cambia el estado o el destinatario de un requerimiento")
    public ResponseEntity<Object> updateRequerimiento(@PathVariable Long id, @Valid @RequestBody RequerimientoActualizarRequest request)
            throws NotFoundException, ForbiddenException, BadRequestException {
        RequerimientoDTO requerimientoActualizado = requerimientoService.actualizarRequerimiento(id, request);
        return responseFactory.ok("Requerimiento actualizado con éxito", requerimientoActualizado);
    }

    @PostMapping(value = "/nuevo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Crea un requerimiento con adjuntos opcionales")
    public ResponseEntity<Object> createRequerimiento(
            @Valid @RequestPart("datos") RequerimientoCrearRequest request,
            @RequestPart(value = "archivos", required = false) List<MultipartFile> archivos)
            throws NotFoundException, IOException, BadRequestException, ListFullException {
        Requerimiento requerimiento = requerimientoService.crearRequerimiento(request, archivos);
        return responseFactory.created("Se ha creado el requerimiento", requerimientoMapper.toDTO(requerimiento));
    }

    @PostMapping("/requerimientos/{id}/adjuntar")
    @Operation(summary = "Adjunta archivos a un requerimiento")
    public ResponseEntity<Object> adjuntarArchivos(@PathVariable Long id, @RequestParam("archivos") List<MultipartFile> archivos)
            throws NotFoundException, ForbiddenException, IOException, BadRequestException, ListFullException {
        List<ArchivoDTO> archivosAdjuntosDTO = requerimientoService.adjuntarArchivos(id, archivos).stream()
                .map(archivoAdjuntoMapper::toDTO)
                .toList();
        return responseFactory.ok("Archivos adjuntados correctamente", archivosAdjuntosDTO);
    }

    @GetMapping("/requerimientos/{id}/archivos")
    @Operation(summary = "Lista los adjuntos de un requerimiento")
    public ResponseEntity<Object> getArchivos(@PathVariable Long id) {
        List<ArchivoDTO> archivosAdjuntosDTO = archivoAdjuntoService.getArchivosAdjuntosByRequerimientoId(id).stream()
                .map(archivoAdjuntoMapper::toDTO)
                .toList();
        return responseFactory.ok("Archivos obtenidos con éxito", archivosAdjuntosDTO);
    }

    @GetMapping("/requerimientos/{idRequerimiento}/archivos/{idArchivo}")
    @Operation(summary = "Obtiene los datos de un adjunto")
    public ResponseEntity<Object> getArchivo(@PathVariable Long idRequerimiento, @PathVariable Long idArchivo) throws NotFoundException {
        ArchivoAdjunto archivoAdjunto = requerimientoService.obtenerArchivoAdjunto(idRequerimiento, idArchivo);
        return responseFactory.ok("Archivo obtenido con éxito", archivoAdjuntoMapper.toDTO(archivoAdjunto));
    }

    @GetMapping("/requerimientos/{idRequerimiento}/archivos/{idArchivo}/descarga")
    @Operation(summary = "Descarga un adjunto")
    public ResponseEntity<Resource> descargarArchivo(@PathVariable Long idRequerimiento, @PathVariable Long idArchivo)
            throws NotFoundException {
        return responseFactory.archivo(requerimientoService.descargarArchivoAdjunto(idRequerimiento, idArchivo));
    }

    @DeleteMapping("/requerimientos/{idRequerimiento}/archivos/{idArchivo}")
    @Operation(summary = "Elimina un adjunto")
    public ResponseEntity<Object> deleteArchivo(@PathVariable Long idRequerimiento, @PathVariable Long idArchivo)
            throws NotFoundException, ForbiddenException {
        ArchivoAdjunto archivoAdjunto = requerimientoService.eliminarArchivoAdjunto(idRequerimiento, idArchivo);
        return responseFactory.ok("Archivo eliminado con éxito", archivoAdjuntoMapper.toDTO(archivoAdjunto));
    }
}
