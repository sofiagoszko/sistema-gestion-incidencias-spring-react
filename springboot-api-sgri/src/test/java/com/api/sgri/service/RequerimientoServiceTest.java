package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.api.sgri.config.Constantes;
import com.api.sgri.dto.RequerimientoActualizarRequest;
import com.api.sgri.dto.RequerimientoCrearRequest;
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
}
