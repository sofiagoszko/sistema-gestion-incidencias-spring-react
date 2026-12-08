package com.api.sgri.service;

import static com.api.sgri.config.Constantes.ESTADO_ABIERTO;
import static com.api.sgri.config.Constantes.ESTADO_ASIGNADO;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.config.AppProperties;
import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.dto.RequerimientoActualizarRequest;
import com.api.sgri.dto.RequerimientoCrearRequest;
import com.api.sgri.dto.RequerimientoDTO;
import com.api.sgri.dto.RequerimientoDTO2;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.ListFullException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.mapper.RequerimientoMapper;
import com.api.sgri.mapper.RequerimientoMapper2;
import com.api.sgri.model.ArchivoAdjunto;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.TipoRequerimiento;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.CategoriaTipoRepository;
import com.api.sgri.repository.RequerimientoRepository;
import com.api.sgri.repository.TipoRequerimientoRepository;
import com.api.sgri.repository.UsuarioEmpresaRepository;
import com.api.sgri.security.UsuarioActual;

@Service
public class RequerimientoService {

    private static final long CODIGO_MINIMO = 1_000_000_000L;
    private static final long CODIGO_LIMITE = 10_000_000_000L;

    private final SecureRandom aleatorio = new SecureRandom();

    @Autowired
    private RequerimientoRepository requerimientoRepository;

    @Autowired
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Autowired
    private TipoRequerimientoRepository tipoRequerimientoRepository;

    @Autowired
    private CategoriaTipoRepository categoriaTipoRepository;

    @Autowired
    private RequerimientoMapper requerimientoMapper;

    @Autowired
    private RequerimientoMapper2 requerimientoMapper2;

    @Autowired
    private ArchivoAdjuntoService archivoAdjuntoService;

    @Autowired
    private AppProperties appProperties;

    @Autowired
    private UsuarioActual usuarioActual;

    @Transactional(rollbackFor = Exception.class)
    public Requerimiento crearRequerimiento(RequerimientoCrearRequest request, List<MultipartFile> archivos)
            throws NotFoundException, IOException, BadRequestException, ListFullException {

        TipoRequerimiento tipoRequerimiento = tipoRequerimientoRepository.findById(request.getTipoRequerimiento())
                .orElseThrow(() -> new NotFoundException("Tipo de requerimiento no encontrado"));

        if (!categoriaTipoRepository.existsByDescripcionAndTipoRequerimiento_Id(request.getCategoriaTipo(), tipoRequerimiento.getId())) {
            throw new BadRequestException("La categoría no corresponde al tipo de requerimiento");
        }

        UsuarioEmpresa usuarioEmisor = usuarioEmpresaRepository.findById(usuarioActual.id())
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
        UsuarioEmpresa usuarioDestinatario = buscarDestinatario(request.getUsuarioDestinatario());

        Requerimiento requerimiento = requerimientoMapper.fromRequest(request, tipoRequerimiento, usuarioEmisor, usuarioDestinatario);
        LocalDateTime ahora = FechaHoraServidor.ahora();
        requerimiento.setFechaHora(FechaHoraServidor.formatear(ahora));
        requerimiento.setEstado(usuarioDestinatario != null ? ESTADO_ASIGNADO : ESTADO_ABIERTO);
        requerimiento.setCodigo(generarCodigo(tipoRequerimiento, ahora.getYear()));

        if (archivos != null && !archivos.isEmpty()) {
            verificarLimiteAdjuntos(0, archivos.size());
            List<ArchivoAdjunto> archivosAdjuntos = new ArrayList<>();
            for (MultipartFile archivo : archivos) {
                archivosAdjuntos.add(archivoAdjuntoService.crear(archivo, requerimiento));
            }
            requerimiento.setArchivosAdjuntos(archivosAdjuntos);
        }

        return requerimientoRepository.save(requerimiento);
    }

    public List<RequerimientoDTO2> obtenerRequerimientos2() {
        return requerimientoRepository.findAll().stream()
                .map(requerimientoMapper2::toDTO)
                .collect(Collectors.toList());
    }

    public List<RequerimientoDTO> obtenerRequerimientos() {
        return requerimientoRepository.findAll().stream()
                .map(requerimientoMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Requerimiento obtenerRequerimientoPorId(Long id) throws NotFoundException {
        return requerimientoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Requerimiento no encontrado"));
    }

    public List<RequerimientoDTO> obtenerRequerimientosPorIdUsuario(Long id) {
        return requerimientoRepository.findByUsuarioDestinatario_Id(id).stream()
        .map(requerimientoMapper::toDTO)
        .collect(Collectors.toList());
    }

    public List<RequerimientoDTO2> obtenerRequerimientosPorIdUsuario2(Long id) {
        return requerimientoRepository.findByUsuarioDestinatario_Id(id).stream()
                .map(requerimientoMapper2::toDTO)
                .collect(Collectors.toList());
    }

    public List<RequerimientoDTO> obtenerRequerimientosPorIdUsuarioEmisor(Long id) {
        return requerimientoRepository.findByUsuarioEmisor_Id(id).stream()
        .map(requerimientoMapper::toDTO)
        .collect(Collectors.toList());
    }

    public List<RequerimientoDTO2> obtenerRequerimientosPorIdUsuarioEmisor2(Long id) {
        return requerimientoRepository.findByUsuarioEmisor_Id(id).stream()
                .map(requerimientoMapper2::toDTO)
                .collect(Collectors.toList());
    }

    public RequerimientoDTO actualizarRequerimiento(Long id, RequerimientoActualizarRequest request)
            throws NotFoundException, ForbiddenException, BadRequestException {
        Requerimiento requerimiento = obtenerRequerimientoPorId(id);
        verificarParte(requerimiento);

        UsuarioEmpresa usuarioDestinatario = buscarDestinatario(request.getUsuarioDestinatario());
        boolean pasaAAsignado = usuarioDestinatario != null && ESTADO_ABIERTO.equals(request.getEstado());
        requerimiento.setEstado(pasaAAsignado ? ESTADO_ASIGNADO : request.getEstado());
        requerimiento.setUsuarioDestinatario(usuarioDestinatario);

        return requerimientoMapper.toDTO(requerimientoRepository.save(requerimiento));
    }

    @Transactional(rollbackFor = Exception.class)
    public List<ArchivoAdjunto> adjuntarArchivos(Long requerimientoId, List<MultipartFile> archivos)
            throws NotFoundException, ForbiddenException, IOException, BadRequestException, ListFullException {
        Requerimiento requerimiento = obtenerRequerimientoPorId(requerimientoId);
        verificarParte(requerimiento);
        verificarLimiteAdjuntos(requerimiento.getArchivosAdjuntos().size(), archivos.size());

        List<ArchivoAdjunto> archivosCargados = new ArrayList<>();
        for (MultipartFile archivo : archivos) {
            ArchivoAdjunto archivoAdjunto = archivoAdjuntoService.crear(archivo, requerimiento);
            archivosCargados.add(archivoAdjunto);
            requerimiento.getArchivosAdjuntos().add(archivoAdjunto);
        }

        requerimientoRepository.save(requerimiento);
        return archivosCargados;
    }

    public ArchivoAdjunto obtenerArchivoAdjunto(Long requerimientoId, Long archivoId) throws NotFoundException {
        return archivoAdjuntoService.obtenerDeRequerimiento(archivoId, requerimientoId);
    }

    public ArchivoDescarga descargarArchivoAdjunto(Long requerimientoId, Long archivoId) throws NotFoundException {
        return archivoAdjuntoService.descargar(obtenerArchivoAdjunto(requerimientoId, archivoId));
    }

    @Transactional(rollbackFor = Exception.class)
    public ArchivoAdjunto eliminarArchivoAdjunto(Long requerimientoId, Long archivoId)
            throws NotFoundException, ForbiddenException {
        verificarParte(obtenerRequerimientoPorId(requerimientoId));
        return archivoAdjuntoService.eliminar(archivoAdjuntoService.obtenerDeRequerimiento(archivoId, requerimientoId));
    }

    public void verificarParte(Requerimiento requerimiento) throws ForbiddenException {
        Long id = usuarioActual.id();
        boolean esEmisor = id.equals(requerimiento.getUsuarioEmisor().getId());
        boolean esDestinatario = requerimiento.getUsuarioDestinatario() != null
                && id.equals(requerimiento.getUsuarioDestinatario().getId());
        if (!esEmisor && !esDestinatario) {
            throw new ForbiddenException("Solo el emisor o el destinatario pueden modificar el requerimiento");
        }
    }

    private UsuarioEmpresa buscarDestinatario(Long usuarioDestinatarioId) throws BadRequestException {
        if (usuarioDestinatarioId == null) {
            return null;
        }
        return usuarioEmpresaRepository.findById(usuarioDestinatarioId)
                .orElseThrow(() -> new BadRequestException("El usuario destinatario no existe"));
    }

    private String generarCodigo(TipoRequerimiento tipoRequerimiento, int anio) {
        String codigo;
        do {
            codigo = String.format("%s_%d_%d", tipoRequerimiento.getCodigo(), anio,
                    aleatorio.nextLong(CODIGO_MINIMO, CODIGO_LIMITE));
        } while (requerimientoRepository.existsByCodigo(codigo));
        return codigo;
    }

    private void verificarLimiteAdjuntos(int existentes, int nuevos) throws ListFullException {
        int maximo = appProperties.adjuntos().maxPorEntidad();
        if (existentes + nuevos > maximo) {
            throw new ListFullException("No se pueden adjuntar más de " + maximo + " archivos por requerimiento");
        }
    }
}
