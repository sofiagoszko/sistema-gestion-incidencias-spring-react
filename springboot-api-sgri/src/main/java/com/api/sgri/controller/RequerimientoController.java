package com.api.sgri.controller;

import java.util.List;

import java.io.IOException;

import com.api.sgri.dto.RequerimientoActualizarRequest;
import com.api.sgri.dto.RequerimientoCrearRequest;
import com.api.sgri.dto.RequerimientoDTO2;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.ListFullException;
import com.api.sgri.mapper.RequerimientoMapper2;
import org.springframework.core.io.Resource;

import jakarta.validation.Valid;


import com.api.sgri.exception.NotFoundException;
import com.api.sgri.mapper.ArchivoAdjuntoMapper;
import com.api.sgri.service.ArchivoAdjuntoService;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.ArchivoDTO;
import com.api.sgri.dto.RequerimientoDTO;
import com.api.sgri.mapper.RequerimientoMapper;
import com.api.sgri.model.ArchivoAdjunto;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.response.ResponseFactory;
import com.api.sgri.service.RequerimientoService;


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
    private RequerimientoMapper2 requerimientoMapper2;
    @Autowired
    private ArchivoAdjuntoService archivoAdjuntoService;
    @Autowired
    private ArchivoAdjuntoMapper archivoAdjuntoMapper;


    @GetMapping("/")
    public ResponseEntity<Object> publicRoute() {
        return ResponseEntity.ok("Ruta publica...");
    }


    @GetMapping("/requerimientos")
    public ResponseEntity<Object> getRequerimientos(@RequestParam(required = false) String param) {
        List<RequerimientoDTO2> requerimientos = requerimientoService.obtenerRequerimientos2();
        return responseFactory.ok("Requerimientos obtenidos con éxito", requerimientos);
    }

    @GetMapping("/requerimientos/{id}")
    public ResponseEntity<Object> getRequerimiento(@PathVariable Long id) throws NotFoundException {
        Requerimiento requerimiento = requerimientoService.obtenerRequerimientoPorId(id);
        return responseFactory.ok("Requerimiento obtenido con éxito", requerimientoMapper2.toDTO(requerimiento));
    }


    @GetMapping("/requerimientos/usuario-destinatario/{id}")
    public ResponseEntity<Object> getRequerimientoByUsuarioDestinatario(@PathVariable Long id) throws NotFoundException {
        List<RequerimientoDTO2> requerimientos = requerimientoService.obtenerRequerimientosPorIdUsuario2(id);
        return responseFactory.ok("Requerimientos obtenidos con éxito", requerimientos);
    }

    @GetMapping("/requerimientos/usuario-emisor/{id}")
    public ResponseEntity<Object> getRequerimientoByUsuarioEmisor(@PathVariable Long id) throws NotFoundException {
        List<RequerimientoDTO2> requerimientos = requerimientoService.obtenerRequerimientosPorIdUsuarioEmisor2(id);
        return responseFactory.ok("Requerimientos obtenidos con éxito", requerimientos);
    }

    @PutMapping("/requerimientos/{id}")
    public ResponseEntity<Object> updateRequerimiento(@PathVariable Long id, @Valid @RequestBody RequerimientoActualizarRequest request)
            throws NotFoundException, ForbiddenException, BadRequestException {
        RequerimientoDTO requerimientoActualizado = requerimientoService.actualizarRequerimiento(id, request);
        return responseFactory.ok("Requerimiento actualizado con éxito", requerimientoActualizado);
    }


    @PostMapping(value = "/nuevo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Object> createRequerimiento(
            @Valid @RequestPart("datos") RequerimientoCrearRequest request,
            @RequestPart(value = "archivos", required = false) List<MultipartFile> archivos)
            throws NotFoundException, IOException, BadRequestException, ListFullException {
        Requerimiento requerimiento = requerimientoService.crearRequerimiento(request, archivos);
        return responseFactory.created("Se ha creado el requerimiento", requerimientoMapper.toDTO(requerimiento));
    }

    @PostMapping("/requerimientos/{id}/adjuntar")
    public ResponseEntity<Object> adjuntarArchivos(@PathVariable Long id, @RequestParam("archivos") List<MultipartFile> archivos)
            throws NotFoundException, ForbiddenException, IOException, BadRequestException, ListFullException {
        List<ArchivoDTO> archivosAdjuntosDTO = requerimientoService.adjuntarArchivos(id, archivos).stream()
                .map(archivoAdjuntoMapper::toDTO)
                .toList();
        return responseFactory.ok("Archivos adjuntados correctamente", archivosAdjuntosDTO);
    }

    @GetMapping("/requerimientos/{id}/archivos")
    public ResponseEntity<Object> getArchivos(@PathVariable Long id) {
        List<ArchivoDTO> archivosAdjuntosDTO = archivoAdjuntoService.getArchivosAdjuntosByRequerimientoId(id).stream()
                .map(archivoAdjuntoMapper::toDTO)
                .toList();
        return responseFactory.ok("Archivos obtenidos con éxito", archivosAdjuntosDTO);
    }

    @GetMapping("/requerimientos/{idRequerimiento}/archivos/{idArchivo}")
    public ResponseEntity<Object> getArchivo(@PathVariable Long idRequerimiento, @PathVariable Long idArchivo) throws NotFoundException {
        ArchivoAdjunto archivoAdjunto = requerimientoService.obtenerArchivoAdjunto(idRequerimiento, idArchivo);
        return responseFactory.ok("Archivo obtenido con éxito", archivoAdjuntoMapper.toDTO(archivoAdjunto));
    }

    @GetMapping("/requerimientos/{idRequerimiento}/archivos/{idArchivo}/descarga")
    public ResponseEntity<Resource> descargarArchivo(@PathVariable Long idRequerimiento, @PathVariable Long idArchivo)
            throws NotFoundException {
        return responseFactory.archivo(requerimientoService.descargarArchivoAdjunto(idRequerimiento, idArchivo));
    }

    @DeleteMapping("/requerimientos/{idRequerimiento}/archivos/{idArchivo}")
    public ResponseEntity<Object> deleteArchivo(@PathVariable Long idRequerimiento, @PathVariable Long idArchivo)
            throws NotFoundException, ForbiddenException {
        ArchivoAdjunto archivoAdjunto = requerimientoService.eliminarArchivoAdjunto(idRequerimiento, idArchivo);
        return responseFactory.ok("Archivo eliminado con éxito", archivoAdjuntoMapper.toDTO(archivoAdjunto));
    }

}
