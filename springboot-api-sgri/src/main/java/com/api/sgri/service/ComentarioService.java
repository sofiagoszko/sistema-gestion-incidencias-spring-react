package com.api.sgri.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.config.AppProperties;
import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.dto.ComentarioCrearRequest;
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
    private AppProperties appProperties;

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
            verificarLimiteAdjuntos(0, archivos.size());
            List<ArchivoComentario> archivosComentario = new ArrayList<>();
            for (MultipartFile archivo : archivos) {
                archivosComentario.add(archivoComentarioService.crear(archivo, comentario));
            }
            comentario.setArchivosComentario(archivosComentario);
        }

        return comentarioRepository.save(comentario);
    }

    public List<Comentario> getComentariosByRequerimiento(Long requerimientoID) {
        return comentarioRepository.findByRequerimiento_Id(requerimientoID);
    }

    public List<Comentario> getComentariosByUsuarioEmisor(Long usuarioEmisorID) {
        return comentarioRepository.findByUsuarioEmisorComentario_Id(usuarioEmisorID);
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
        verificarLimiteAdjuntos(comentario.getArchivosComentario().size(), archivos.size());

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

    private void verificarLimiteAdjuntos(int existentes, int nuevos) throws ListFullException {
        int maximo = appProperties.adjuntos().maxPorEntidad();
        if (existentes + nuevos > maximo) {
            throw new ListFullException("No se pueden adjuntar más de " + maximo + " archivos por comentario");
        }
    }
}
