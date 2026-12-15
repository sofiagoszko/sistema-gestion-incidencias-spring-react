package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.api.sgri.dto.ComentarioCrearRequest;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.mapper.ComentarioMapper;
import com.api.sgri.model.Comentario;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.ComentarioRepository;
import com.api.sgri.security.UsuarioActual;

@ExtendWith(MockitoExtension.class)
class ComentarioServiceTest {

    private static final Long ID_REQUERIMIENTO = 50L;
    private static final Long ID_USUARIO = 1L;

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private ArchivoComentarioService archivoComentarioService;

    @Mock
    private RequerimientoService requerimientoService;

    @Mock
    private UsuarioEmpresaService usuarioEmpresaService;

    @Mock
    private ComentarioMapper comentarioMapper;

    @Mock
    private UsuarioActual usuarioActual;

    @InjectMocks
    private ComentarioService comentarioService;

    private final Requerimiento requerimiento = new Requerimiento();

    private static ComentarioCrearRequest comentario() {
        ComentarioCrearRequest request = new ComentarioCrearRequest();
        request.setAsunto("Avance");
        request.setDescripcion("Ya se pidió el repuesto");
        return request;
    }

    @Test
    void elComentarioTomaElEmisorDelTokenYLaFechaDelServidor() throws Exception {
        UsuarioEmpresa emisor = new UsuarioEmpresa();
        emisor.setId(ID_USUARIO);
        when(requerimientoService.obtenerRequerimientoPorId(ID_REQUERIMIENTO)).thenReturn(requerimiento);
        when(usuarioActual.id()).thenReturn(ID_USUARIO);
        when(usuarioEmpresaService.getUsuarioEmpresaByIdEntity(ID_USUARIO)).thenReturn(emisor);
        when(comentarioMapper.fromRequest(any(), any(), any())).thenCallRealMethod();
        when(comentarioRepository.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        Comentario creado = comentarioService.crearComentario(ID_REQUERIMIENTO, comentario(), null);

        verify(requerimientoService).verificarParte(requerimiento);
        assertThat(creado.getUsuarioEmisorComentario()).isSameAs(emisor);
        assertThat(creado.getRequerimiento()).isSameAs(requerimiento);
        assertThat(creado.getFecha_hora()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}");
    }

    @Test
    void losComentariosDeUnUsuarioSePaginanIgnorandoElOrdenPedido() {
        Pageable esperado = PageRequest.of(1, 20, Sort.by(Sort.Direction.DESC, "id"));
        when(comentarioRepository.findByUsuarioEmisorComentario_Id(ID_USUARIO, esperado)).thenReturn(Page.empty(esperado));

        assertThat(comentarioService.getComentariosByUsuarioEmisor(ID_USUARIO,
                PageRequest.of(1, 20, Sort.by("usuarioEmisorComentario.password"))).contenido()).isEmpty();
    }

    @Test
    void quienNoEsParteNoPuedeComentar() throws Exception {
        when(requerimientoService.obtenerRequerimientoPorId(ID_REQUERIMIENTO)).thenReturn(requerimiento);
        doThrow(new ForbiddenException()).when(requerimientoService).verificarParte(requerimiento);

        assertThatThrownBy(() -> comentarioService.crearComentario(ID_REQUERIMIENTO, comentario(), null))
                .isInstanceOf(ForbiddenException.class);
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void quienNoEsParteNoPuedeBorrarAdjuntosDeComentarios() throws Exception {
        Comentario existente = new Comentario();
        existente.setRequerimiento(requerimiento);
        when(comentarioRepository.findById(5L)).thenReturn(Optional.of(existente));
        doThrow(new ForbiddenException()).when(requerimientoService).verificarParte(requerimiento);

        assertThatThrownBy(() -> comentarioService.eliminarArchivoComentario(5L, 7L))
                .isInstanceOf(ForbiddenException.class);
        verify(archivoComentarioService, never()).eliminar(any());
    }
}
