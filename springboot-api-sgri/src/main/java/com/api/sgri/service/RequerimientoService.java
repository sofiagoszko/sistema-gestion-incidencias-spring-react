package com.api.sgri.service;

import static com.api.sgri.config.Constantes.ESTADO_ABIERTO;
import static com.api.sgri.config.Constantes.ESTADO_ASIGNADO;
import static com.api.sgri.config.Constantes.ESTADO_CERRADO;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.config.AppProperties;
import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.dto.FiltroRequerimientos;
import com.api.sgri.dto.PaginaDTO;
import com.api.sgri.dto.RequerimientoActualizarRequest;
import com.api.sgri.dto.RequerimientoCrearRequest;
import com.api.sgri.dto.RequerimientoDTO;
import com.api.sgri.dto.ResumenDTO;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.ListFullException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.mapper.RequerimientoMapper;
import com.api.sgri.model.ArchivoAdjunto;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.TipoRequerimiento;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.CategoriaTipoRepository;
import com.api.sgri.repository.RequerimientoRepository;
import com.api.sgri.repository.RequerimientoSpecifications;
import com.api.sgri.repository.TipoRequerimientoRepository;
import com.api.sgri.repository.UsuarioEmpresaRepository;
import com.api.sgri.security.UsuarioActual;

@Service
public class RequerimientoService {

    private static final long CODIGO_MINIMO = 1_000_000_000L;
    private static final long CODIGO_LIMITE = 10_000_000_000L;
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("fechaHora", "prioridad", "estado", "codigo");
    private static final Sort ORDEN_POR_DEFECTO = Sort.by(Sort.Direction.DESC, "fechaHora");
    private static final Sort DESEMPATE = Sort.by(Sort.Direction.DESC, "id");
    static final String ORDEN_NO_PERMITIDO = "Solo se puede ordenar por fechaHora, prioridad, estado o codigo";
    static final String RANGO_INVALIDO = "La fecha desde debe ser anterior a la fecha hasta";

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

    @Transactional(readOnly = true)
    public PaginaDTO<RequerimientoDTO> buscarRequerimientos(FiltroRequerimientos filtro, Pageable pageable)
            throws BadRequestException {
        if (filtro.desde() != null && filtro.hasta() != null && !filtro.desde().isBefore(filtro.hasta())) {
            throw new BadRequestException(RANGO_INVALIDO);
        }
        Pageable paginado = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ordenValidado(pageable.getSort()));

        Specification<Requerimiento> especificacion = Specification.allOf(
                RequerimientoSpecifications.conEstado(filtro.estado()),
                RequerimientoSpecifications.conPrioridad(filtro.prioridad()),
                RequerimientoSpecifications.conTipo(filtro.tipo()),
                RequerimientoSpecifications.conCategoria(filtro.categoria()),
                RequerimientoSpecifications.conEmisor(filtro.emisor()),
                RequerimientoSpecifications.conDestinatario(filtro.destinatario()),
                RequerimientoSpecifications.desde(fechaHoraServidor(filtro.desde())),
                RequerimientoSpecifications.antesDe(fechaHoraServidor(filtro.hasta())));

        return PaginaDTO.de(requerimientoRepository.findAll(especificacion, paginado).map(requerimientoMapper::toDTO));
    }

    @Transactional(readOnly = true)
    public ResumenDTO obtenerResumen() {
        Long id = usuarioActual.id();
        Specification<Requerimiento> emitidos = RequerimientoSpecifications.conEmisor(id);
        Specification<Requerimiento> recibidos = RequerimientoSpecifications.conDestinatario(id);
        return new ResumenDTO(
                new ResumenDTO.Solicitudes(
                        contar(emitidos, ESTADO_ABIERTO),
                        contar(emitidos, ESTADO_ASIGNADO),
                        contar(emitidos, ESTADO_CERRADO)),
                new ResumenDTO.Asignaciones(
                        contar(recibidos, ESTADO_ASIGNADO),
                        contar(recibidos, ESTADO_CERRADO)));
    }

    public Requerimiento obtenerRequerimientoPorId(Long id) throws NotFoundException {
        return requerimientoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Requerimiento no encontrado"));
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

    private long contar(Specification<Requerimiento> requerimientos, String estado) {
        return requerimientoRepository.count(requerimientos.and(RequerimientoSpecifications.conEstado(estado)));
    }

    private static Sort ordenValidado(Sort pedido) throws BadRequestException {
        if (pedido.isUnsorted()) {
            return ORDEN_POR_DEFECTO.and(DESEMPATE);
        }
        for (Sort.Order orden : pedido) {
            if (!CAMPOS_ORDENABLES.contains(orden.getProperty())) {
                throw new BadRequestException(ORDEN_NO_PERMITIDO);
            }
        }
        return pedido.and(DESEMPATE);
    }

    private static String fechaHoraServidor(Instant instante) {
        return instante == null ? null : FechaHoraServidor.formatear(LocalDateTime.ofInstant(instante, ZoneOffset.UTC));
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
