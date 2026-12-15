package com.api.sgri.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.dto.ComentarioCrearRequest;
import com.api.sgri.dto.ComentarioDTO;
import com.api.sgri.dto.PaginaDTO;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.ListFullException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.mapper.ComentarioMapper;
import com.api.sgri.model.ArchivoComentario;
import com.api.sgri.model.Comentario;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.ComentarioRepository;
import com.api.sgri.security.UsuarioActual;

@Service
public class ComentarioService {

    private static final Sort MAS_RECIENTES_PRIMERO = Sort.by(Sort.Direction.DESC, "id");

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private ArchivoComentarioService archivoComentarioService;

    @Autowired
    private RequerimientoService requerimientoService;

    @Autowired
    private UsuarioEmpresaService usuarioEmpresaService;

    @Autowired
    private ComentarioMapper comentarioMapper;

    @Autowired
    private LimiteAdjuntos limiteAdjuntos;

    @Autowired
    private UsuarioActual usuarioActual;

    @Transactional(rollbackFor = Exception.class)
    public Comentario crearComentario(Long requerimientoId, ComentarioCrearRequest request, List<MultipartFile> archivos)
            throws NotFoundException, ForbiddenException, IOException, BadRequestException, ListFullException {
        Requerimiento requerimiento = requerimientoService.obtenerRequerimientoPorId(requerimientoId);
        requerimientoService.verificarParte(requerimiento);
        UsuarioEmpresa usuarioEmisor = usuarioEmpresaService.getUsuarioEmpresaByIdEntity(usuarioActual.id());

        Comentario comentario = comentarioMapper.fromRequest(request, usuarioEmisor, requerimiento);
        comentario.setFecha_hora(FechaHoraServidor.formatear(FechaHoraServidor.ahora()));

        if (archivos != null && !archivos.isEmpty()) {
            limiteAdjuntos.verificar(0, archivos.size());
            List<ArchivoComentario> archivosComentario = new ArrayList<>();
            for (MultipartFile archivo : archivos) {
                archivosComentario.add(archivoComentarioService.crear(archivo, comentario));
            }
            comentario.setArchivosComentario(archivosComentario);
        }

        return comentarioRepository.save(comentario);
    }

    public List<Comentario> getComentariosByRequerimiento(Long requerimientoID) {
        return comentarioRepository.findByRequerimiento_IdOrderByIdDesc(requerimientoID);
    }

    @Transactional(readOnly = true)
    public PaginaDTO<ComentarioDTO> getComentariosByUsuarioEmisor(Long usuarioEmisorID, Pageable pageable) {
        Pageable paginado = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), MAS_RECIENTES_PRIMERO);
        return PaginaDTO.de(comentarioRepository.findByUsuarioEmisorComentario_Id(usuarioEmisorID, paginado)
                .map(comentarioMapper::toDTO));
    }

    public Comentario getComentarioById(Long id) throws NotFoundException {
        return comentarioRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Comentario no encontrado"));
    }

    @Transactional(rollbackFor = Exception.class)
    public List<ArchivoComentario> adjuntarArchivoComentario(Long comentarioId, List<MultipartFile> archivos)
            throws NotFoundException, ForbiddenException, IOException, BadRequestException, ListFullException {
        Comentario comentario = getComentarioById(comentarioId);
        requerimientoService.verificarParte(comentario.getRequerimiento());

        if (comentario.getArchivosComentario() == null) {
            comentario.setArchivosComentario(new ArrayList<>());
        }
        limiteAdjuntos.verificar(comentario.getArchivosComentario().size(), archivos.size());

        List<ArchivoComentario> archivosCargados = new ArrayList<>();
        for (MultipartFile archivo : archivos) {
            ArchivoComentario archivoComentario = archivoComentarioService.crear(archivo, comentario);
            archivosCargados.add(archivoComentario);
            comentario.getArchivosComentario().add(archivoComentario);
        }

        comentarioRepository.save(comentario);
        return archivosCargados;
    }

    public ArchivoComentario obtenerArchivoComentario(Long comentarioId, Long archivoId) throws NotFoundException {
        return archivoComentarioService.obtenerDeComentario(archivoId, comentarioId);
    }

    public ArchivoDescarga descargarArchivoComentario(Long comentarioId, Long archivoId) throws NotFoundException {
        return archivoComentarioService.descargar(obtenerArchivoComentario(comentarioId, archivoId));
    }

    @Transactional(rollbackFor = Exception.class)
    public ArchivoComentario eliminarArchivoComentario(Long comentarioId, Long archivoId)
            throws NotFoundException, ForbiddenException {
        requerimientoService.verificarParte(getComentarioById(comentarioId).getRequerimiento());
        return archivoComentarioService.eliminar(archivoComentarioService.obtenerDeComentario(archivoId, comentarioId));
    }
}
