package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;

import com.api.sgri.config.Constantes;
import com.api.sgri.dto.RequerimientoActualizarRequest;
import com.api.sgri.dto.FiltroRequerimientos;
import com.api.sgri.dto.PaginaDTO;
import com.api.sgri.dto.RequerimientoCrearRequest;
import com.api.sgri.dto.RequerimientoListadoDTO;
import com.api.sgri.dto.ResumenDTO;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.mapper.RequerimientoMapper;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.TipoRequerimiento;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.CategoriaTipoRepository;
import com.api.sgri.repository.RequerimientoRepository;
import com.api.sgri.repository.TipoRequerimientoRepository;
import com.api.sgri.repository.UsuarioEmpresaRepository;
import com.api.sgri.security.UsuarioActual;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

@ExtendWith(MockitoExtension.class)
class RequerimientoServiceTest {

    private static final Long ID_EMISOR = 1L;
    private static final Long ID_DESTINATARIO = 2L;
    private static final Long ID_AJENO = 3L;
    private static final Long ID_TIPO = 10L;

    @Mock
    private RequerimientoRepository requerimientoRepository;

    @Mock
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Mock
    private TipoRequerimientoRepository tipoRequerimientoRepository;

    @Mock
    private CategoriaTipoRepository categoriaTipoRepository;

    @Mock
    private RequerimientoMapper requerimientoMapper;

    @Mock
    private ArchivoAdjuntoService archivoAdjuntoService;

    @Mock
    private UsuarioActual usuarioActual;

    @InjectMocks
    private RequerimientoService requerimientoService;

    private static UsuarioEmpresa usuario(Long id) {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setId(id);
        return usuario;
    }

    private static TipoRequerimiento tipo() {
        TipoRequerimiento tipo = new TipoRequerimiento();
        tipo.setId(ID_TIPO);
        tipo.setCodigo("REH");
        return tipo;
    }

    private static Requerimiento requerimientoExistente() {
        Requerimiento requerimiento = new Requerimiento();
        requerimiento.setId(50L);
        requerimiento.setEstado(Constantes.ESTADO_ASIGNADO);
        requerimiento.setUsuarioEmisor(usuario(ID_EMISOR));
        requerimiento.setUsuarioDestinatario(usuario(ID_DESTINATARIO));
        return requerimiento;
    }

    private static RequerimientoCrearRequest alta(Long destinatario) {
        RequerimientoCrearRequest request = new RequerimientoCrearRequest();
        request.setAsunto("Falla de impresora");
        request.setDescripcion("No imprime");
        request.setPrioridad("Alta");
        request.setCategoriaTipo("Hardware");
        request.setTipoRequerimiento(ID_TIPO);
        request.setUsuarioDestinatario(destinatario);
        return request;
    }

    private static RequerimientoActualizarRequest actualizacion(String estado, Long destinatario) {
        RequerimientoActualizarRequest request = new RequerimientoActualizarRequest();
        request.setEstado(estado);
        request.setUsuarioDestinatario(destinatario);
        return request;
    }

    private void prepararTipo(boolean categoriaDelTipo) {
        when(tipoRequerimientoRepository.findById(ID_TIPO)).thenReturn(Optional.of(tipo()));
        when(categoriaTipoRepository.existsByDescripcionAndTipoRequerimiento_Id("Hardware", ID_TIPO))
                .thenReturn(categoriaDelTipo);
    }

    private void prepararEmisor() {
        when(usuarioActual.id()).thenReturn(ID_EMISOR);
        when(usuarioEmpresaRepository.findById(ID_EMISOR)).thenReturn(Optional.of(usuario(ID_EMISOR)));
    }

    private void prepararAlta() {
        prepararTipo(true);
        prepararEmisor();
        when(requerimientoMapper.fromRequest(any(), any(), any(), any())).thenCallRealMethod();
        when(requerimientoRepository.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void elAltaTomaElEmisorDelTokenYLosDatosDelServidor() throws Exception {
        prepararAlta();

        Requerimiento creado = requerimientoService.crearRequerimiento(alta(null), null);

        assertThat(creado.getId()).isNull();
        assertThat(creado.getUsuarioEmisor().getId()).isEqualTo(ID_EMISOR);
        assertThat(creado.getUsuarioDestinatario()).isNull();
        assertThat(creado.getEstado()).isEqualTo(Constantes.ESTADO_ABIERTO);
        assertThat(creado.getCodigo()).matches("REH_\\d{4}_\\d{10}");
        assertThat(creado.getFechaHora()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}");
        assertThat(creado.getCodigo()).contains("_" + creado.getFechaHora().substring(0, 4) + "_");
    }

    @Test
    void conDestinatarioElAltaQuedaAsignada() throws Exception {
        prepararAlta();
        when(usuarioEmpresaRepository.findById(ID_DESTINATARIO)).thenReturn(Optional.of(usuario(ID_DESTINATARIO)));

        Requerimiento creado = requerimientoService.crearRequerimiento(alta(ID_DESTINATARIO), null);

        assertThat(creado.getEstado()).isEqualTo(Constantes.ESTADO_ASIGNADO);
        assertThat(creado.getUsuarioDestinatario().getId()).isEqualTo(ID_DESTINATARIO);
    }

    @Test
    void regeneraElCodigoSiYaExiste() throws Exception {
        prepararAlta();
        when(requerimientoRepository.existsByCodigo(anyString())).thenReturn(true, false);

        requerimientoService.crearRequerimiento(alta(null), null);

        verify(requerimientoRepository, times(2)).existsByCodigo(anyString());
    }

    @Test
    void rechazaUnaCategoriaQueNoEsDelTipo() {
        prepararTipo(false);

        assertThatThrownBy(() -> requerimientoService.crearRequerimiento(alta(null), null))
                .isInstanceOf(BadRequestException.class);
        verify(requerimientoRepository, never()).save(any());
    }

    @Test
    void rechazaUnDestinatarioInexistente() {
        prepararTipo(true);
        prepararEmisor();
        when(usuarioEmpresaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> requerimientoService.crearRequerimiento(alta(99L), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("El usuario destinatario no existe");
        verify(requerimientoRepository, never()).save(any());
    }

    @Test
    void quienNoEsParteNoPuedeActualizar() {
        when(requerimientoRepository.findById(50L)).thenReturn(Optional.of(requerimientoExistente()));
        when(usuarioActual.id()).thenReturn(ID_AJENO);

        assertThatThrownBy(() -> requerimientoService.actualizarRequerimiento(50L, actualizacion(Constantes.ESTADO_CERRADO, null)))
                .isInstanceOf(ForbiddenException.class);
        verify(requerimientoRepository, never()).save(any());
    }

    @Test
    void elDestinatarioPuedeActualizarYUnAbiertoConDestinatarioPasaAAsignado() throws Exception {
        Requerimiento requerimiento = requerimientoExistente();
        when(requerimientoRepository.findById(50L)).thenReturn(Optional.of(requerimiento));
        when(usuarioActual.id()).thenReturn(ID_DESTINATARIO);
        when(usuarioEmpresaRepository.findById(ID_AJENO)).thenReturn(Optional.of(usuario(ID_AJENO)));
        when(requerimientoRepository.save(requerimiento)).thenReturn(requerimiento);

        requerimientoService.actualizarRequerimiento(50L, actualizacion(Constantes.ESTADO_ABIERTO, ID_AJENO));

        assertThat(requerimiento.getEstado()).isEqualTo(Constantes.ESTADO_ASIGNADO);
        assertThat(requerimiento.getUsuarioDestinatario().getId()).isEqualTo(ID_AJENO);
    }

    @Test
    void elEmisorPuedeCerrarSinDestinatario() throws Exception {
        Requerimiento requerimiento = requerimientoExistente();
        when(requerimientoRepository.findById(50L)).thenReturn(Optional.of(requerimiento));
        when(usuarioActual.id()).thenReturn(ID_EMISOR);
        when(requerimientoRepository.save(requerimiento)).thenReturn(requerimiento);

        requerimientoService.actualizarRequerimiento(50L, actualizacion(Constantes.ESTADO_CERRADO, null));

        assertThat(requerimiento.getEstado()).isEqualTo(Constantes.ESTADO_CERRADO);
        assertThat(requerimiento.getUsuarioDestinatario()).isNull();
    }

    @Test
    void rechazaUnAsignadoSinDestinatario() {
        when(requerimientoRepository.findById(50L)).thenReturn(Optional.of(requerimientoExistente()));
        when(usuarioActual.id()).thenReturn(ID_EMISOR);

        assertThatThrownBy(() -> requerimientoService.actualizarRequerimiento(50L, actualizacion(Constantes.ESTADO_ASIGNADO, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(RequerimientoService.ASIGNADO_SIN_DESTINATARIO);
        verify(requerimientoRepository, never()).save(any());
    }

    @Test
    void quienNoEsParteNoPuedeAdjuntar() {
        when(requerimientoRepository.findById(50L)).thenReturn(Optional.of(requerimientoExistente()));
        when(usuarioActual.id()).thenReturn(ID_AJENO);
        MockMultipartFile archivo = new MockMultipartFile("archivos", "a.pdf", "application/pdf", new byte[] { 1 });

        assertThatThrownBy(() -> requerimientoService.adjuntarArchivos(50L, List.of(archivo)))
                .isInstanceOf(ForbiddenException.class);
        verify(requerimientoRepository, never()).save(any());
    }

    @Test
    void quienNoEsParteNoPuedeBorrarAdjuntos() {
        when(requerimientoRepository.findById(50L)).thenReturn(Optional.of(requerimientoExistente()));
        when(usuarioActual.id()).thenReturn(ID_AJENO);

        assertThatThrownBy(() -> requerimientoService.eliminarArchivoAdjunto(50L, 7L))
                .isInstanceOf(ForbiddenException.class);
        verify(archivoAdjuntoService, never()).eliminar(any());
    }

    private static final FiltroRequerimientos SIN_FILTROS = new FiltroRequerimientos(null, null, null, null, null, null, null, null);

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<Specification<Requerimiento>> capturarBusqueda(ArgumentCaptor<Pageable> pagina) {
        ArgumentCaptor<Specification<Requerimiento>> especificacion = ArgumentCaptor.forClass(Specification.class);
        verify(requerimientoRepository).findAll(especificacion.capture(), pagina.capture());
        return especificacion;
    }

    @SuppressWarnings("unchecked")
    private void devolverPaginaCon(Requerimiento... requerimientos) {
        when(requerimientoRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocacion -> new PageImpl<>(List.of(requerimientos), invocacion.getArgument(1), requerimientos.length));
    }

    @Test
    @SuppressWarnings("unchecked")
    void noPermiteOrdenarPorCamposFueraDeLaWhitelist() {
        assertThatThrownBy(() -> requerimientoService.buscarRequerimientos(SIN_FILTROS,
                PageRequest.of(0, 5, Sort.by("usuarioEmisor.password"))))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(RequerimientoService.ORDEN_NO_PERMITIDO);
        verify(requerimientoRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void sinOrdenPideLosMasRecientesPrimeroYDevuelveLaPaginaMapeada() throws Exception {
        Requerimiento requerimiento = requerimientoExistente();
        RequerimientoListadoDTO dto = new RequerimientoListadoDTO(50L, "REH_2026_1", Constantes.ESTADO_ASIGNADO, "Alta", "REH",
                "Hardware", "Falla de impresora", "2026-12-08T03:00:00", null, null);
        devolverPaginaCon(requerimiento);
        when(requerimientoMapper.toListado(requerimiento)).thenReturn(dto);

        PaginaDTO<RequerimientoListadoDTO> pagina = requerimientoService.buscarRequerimientos(SIN_FILTROS, PageRequest.of(2, 5));

        ArgumentCaptor<Pageable> pedido = ArgumentCaptor.forClass(Pageable.class);
        capturarBusqueda(pedido);
        assertThat(pedido.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pedido.getValue().getPageSize()).isEqualTo(5);
        assertThat(pedido.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "fechaHora", "id"));
        assertThat(pagina.contenido()).containsExactly(dto);
        assertThat(pagina.pagina()).isEqualTo(2);
        assertThat(pagina.tamanio()).isEqualTo(5);
        assertThat(pagina.totalElementos()).isEqualTo(11);
        assertThat(pagina.totalPaginas()).isEqualTo(3);
    }

    @Test
    void respetaUnOrdenPermitidoYDesempataPorId() throws Exception {
        devolverPaginaCon();

        requerimientoService.buscarRequerimientos(SIN_FILTROS, PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "estado")));

        ArgumentCaptor<Pageable> pedido = ArgumentCaptor.forClass(Pageable.class);
        capturarBusqueda(pedido);
        assertThat(pedido.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Order.asc("estado"), Sort.Order.desc("id")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void rechazaUnRangoDeFechasInvertido() {
        Instant instante = Instant.parse("2026-12-08T03:00:00Z");

        assertThatThrownBy(() -> requerimientoService.buscarRequerimientos(
                new FiltroRequerimientos(null, null, null, null, null, null, instante, instante), PageRequest.of(0, 5)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(RequerimientoService.RANGO_INVALIDO);
        verify(requerimientoRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sinFiltrosNoAgregaNingunaCondicion() throws Exception {
        devolverPaginaCon();

        requerimientoService.buscarRequerimientos(SIN_FILTROS, PageRequest.of(0, 5));

        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Root<Requerimiento> root = mock(Root.class);
        assertThat(capturarBusqueda(ArgumentCaptor.forClass(Pageable.class)).getValue()
                .toPredicate(root, mock(CriteriaQuery.class), cb)).isNull();
        verifyNoInteractions(cb, root);
    }

    @Test
    @SuppressWarnings("unchecked")
    void traduceCadaFiltroAUnaCondicionParametrizada() throws Exception {
        devolverPaginaCon();
        FiltroRequerimientos filtro = new FiltroRequerimientos(Constantes.ESTADO_ABIERTO, "Urgente", ID_TIPO, "Hardware",
                ID_EMISOR, ID_DESTINATARIO, Instant.parse("2026-12-08T03:00:00Z"), Instant.parse("2026-12-09T03:00:00Z"));

        requerimientoService.buscarRequerimientos(filtro, PageRequest.of(0, 5));

        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Root<Requerimiento> root = mock(Root.class);
        Path<Object> ruta = mock(Path.class);
        doReturn(ruta).when(root).get(anyString());
        doReturn(ruta).when(ruta).get(anyString());
        capturarBusqueda(ArgumentCaptor.forClass(Pageable.class)).getValue().toPredicate(root, mock(CriteriaQuery.class), cb);

        verify(cb).equal(ruta, Constantes.ESTADO_ABIERTO);
        verify(cb).equal(ruta, "Urgente");
        verify(root).get("prioridad");
        verify(cb).equal(ruta, ID_TIPO);
        verify(cb).equal(ruta, "Hardware");
        verify(cb).equal(ruta, ID_EMISOR);
        verify(cb).equal(ruta, ID_DESTINATARIO);
        verify(root).get("tipoRequerimiento");
        verify(root).get("usuarioEmisor");
        verify(root).get("usuarioDestinatario");
        verify(cb).greaterThanOrEqualTo((Path<String>) (Path<?>) ruta, "2026-12-08T03:00:00");
        verify(cb).lessThan((Path<String>) (Path<?>) ruta, "2026-12-09T03:00:00");
    }

    @Test
    @SuppressWarnings("unchecked")
    void elResumenCuentaPorEstadoLosRequerimientosDelUsuarioDelToken() {
        when(usuarioActual.id()).thenReturn(ID_EMISOR);
        when(requerimientoRepository.count(any(Specification.class))).thenReturn(1L, 2L, 3L, 4L, 5L);

        ResumenDTO resumen = requerimientoService.obtenerResumen();

        assertThat(resumen).isEqualTo(new ResumenDTO(
                new ResumenDTO.Solicitudes(1, 2, 3), new ResumenDTO.Asignaciones(4, 5)));
        ArgumentCaptor<Specification<Requerimiento>> conteos = ArgumentCaptor.forClass(Specification.class);
        verify(requerimientoRepository, times(5)).count(conteos.capture());
        assertThat(conteos.getAllValues().stream().map(RequerimientoServiceTest::condiciones)).containsExactly(
                List.of("usuarioEmisor.id=" + ID_EMISOR, "estado=" + Constantes.ESTADO_ABIERTO),
                List.of("usuarioEmisor.id=" + ID_EMISOR, "estado=" + Constantes.ESTADO_ASIGNADO),
                List.of("usuarioEmisor.id=" + ID_EMISOR, "estado=" + Constantes.ESTADO_CERRADO),
                List.of("usuarioDestinatario.id=" + ID_EMISOR, "estado=" + Constantes.ESTADO_ASIGNADO),
                List.of("usuarioDestinatario.id=" + ID_EMISOR, "estado=" + Constantes.ESTADO_CERRADO));
    }

    @SuppressWarnings("unchecked")
    private static List<String> condiciones(Specification<Requerimiento> especificacion) {
        List<String> condiciones = new ArrayList<>();
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Root<Requerimiento> root = mock(Root.class);
        when(root.get(anyString())).thenAnswer(campo -> {
            Path<Object> ruta = mock(Path.class, campo.<String>getArgument(0));
            lenient().when(ruta.get(anyString())).thenAnswer(sub -> mock(Path.class, ruta + "." + sub.getArgument(0)));
            return ruta;
        });
        when(cb.equal(any(Expression.class), any(Object.class))).thenAnswer(igualdad -> {
            condiciones.add(igualdad.getArgument(0) + "=" + igualdad.getArgument(1));
            return mock(Predicate.class);
        });
        especificacion.toPredicate(root, mock(CriteriaQuery.class), cb);
        return condiciones;
    }
}
