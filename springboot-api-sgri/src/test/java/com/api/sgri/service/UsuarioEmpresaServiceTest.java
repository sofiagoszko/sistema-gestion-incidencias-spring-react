package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.api.sgri.config.PropiedadesDePrueba;
import com.api.sgri.dto.UsuarioActualizarRequest;
import com.api.sgri.dto.UsuarioRegistroRequest;
import com.api.sgri.dto.UsuarioResumenDTO;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.DuplicateUserException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.TooManyRequestsException;
import com.api.sgri.mapper.UsuarioEmpresaMapper;
import com.api.sgri.model.ArchivoAdjunto;
import com.api.sgri.model.ArchivoComentario;
import com.api.sgri.model.CarpetaArchivos;
import com.api.sgri.model.Comentario;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.UsuarioEmpresaRepository;
import com.api.sgri.security.LimitesDeAcceso;
import com.api.sgri.security.UsuarioActual;
import com.api.sgri.service.AlmacenamientoArchivosService.ArchivoGuardado;

@ExtendWith(MockitoExtension.class)
class UsuarioEmpresaServiceTest {

    private static final String PASSWORD_VALIDA = "Segura#2026";
    private static final Long ID_PROPIO = 1L;
    private static final Long ID_AJENO = 2L;

    @Mock
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Mock
    private UsuarioEmpresaMapper usuarioEmpresaMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UsuarioActual usuarioActual;

    @Mock
    private GestionArchivosService gestionArchivosService;

    @InjectMocks
    private UsuarioEmpresaService usuarioEmpresaService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(usuarioEmpresaService, "limitesDeAcceso", new LimitesDeAcceso(PropiedadesDePrueba.crear()));
    }

    private UsuarioRegistroRequest registroValido() {
        UsuarioRegistroRequest request = new UsuarioRegistroRequest();
        request.setNombre("Ana");
        request.setApellido("Pérez");
        request.setEmail("ana@empresa.com");
        request.setUserName("aperez");
        request.setLegajo(1234);
        request.setCargo("Gerente");
        request.setDepartamento("Compras");
        request.setPassword(PASSWORD_VALIDA);
        return request;
    }

    private UsuarioActualizarRequest actualizacion(String email, String password) {
        UsuarioActualizarRequest request = new UsuarioActualizarRequest();
        request.setEmail(email);
        request.setCargo("Analista");
        request.setDepartamento("Ventas");
        request.setPassword(password);
        return request;
    }

    private static UsuarioActualizarRequest conPasswordActual(UsuarioActualizarRequest request, String passwordActual) {
        request.setPasswordActual(passwordActual);
        return request;
    }

    private UsuarioEmpresa usuarioExistente() {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setId(ID_PROPIO);
        usuario.setNombre("Ana");
        usuario.setEmail("ana@empresa.com");
        usuario.setUserName("aperez");
        usuario.setLegajo(1234);
        usuario.setPassword("hash-actual");
        usuario.setRequerimientosEmitidos(new ArrayList<>());
        usuario.setRequerimientosPropietario(new ArrayList<>());
        usuario.setComentarios(new ArrayList<>());
        return usuario;
    }

    private static Requerimiento requerimiento(Long id, String... rutas) {
        Requerimiento requerimiento = new Requerimiento();
        requerimiento.setId(id);
        requerimiento.setComentarios(new ArrayList<>());
        for (String ruta : rutas) {
            ArchivoAdjunto archivo = new ArchivoAdjunto();
            archivo.setId((long) ruta.hashCode());
            archivo.setRuta(ruta);
            requerimiento.getArchivosAdjuntos().add(archivo);
        }
        return requerimiento;
    }

    private static Comentario comentario(Long id, String... rutas) {
        Comentario comentario = new Comentario();
        comentario.setId(id);
        for (String ruta : rutas) {
            ArchivoComentario archivo = new ArchivoComentario();
            archivo.setId((long) ruta.hashCode());
            archivo.setRuta(ruta);
            comentario.getArchivosComentario().add(archivo);
        }
        return comentario;
    }

    private UsuarioEmpresa comoUsuarioPropio() {
        UsuarioEmpresa existente = usuarioExistente();
        when(usuarioActual.id()).thenReturn(ID_PROPIO);
        when(usuarioEmpresaRepository.findById(ID_PROPIO)).thenReturn(Optional.of(existente));
        return existente;
    }

    @Test
    void registraUnUsuarioConLaPasswordHasheada() throws Exception {
        when(passwordEncoder.encode(PASSWORD_VALIDA)).thenReturn("hash");
        when(usuarioEmpresaRepository.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        UsuarioEmpresa creado = usuarioEmpresaService.crearUsuarioEmpresa(registroValido());

        verify(usuarioEmpresaRepository).save(creado);
        assertThat(creado.getPassword()).isEqualTo("hash");
        assertThat(creado.getUserName()).isEqualTo("aperez");
    }

    @ParameterizedTest
    @ValueSource(strings = { "Corta#1", "sinmayuscula#1", "SINMINUSCULA#1", "SinNumero#", "SinEspecial1" })
    void rechazaPasswordsQueNoCumplenLaPolitica(String password) {
        UsuarioRegistroRequest request = registroValido();
        request.setPassword(password);

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(UsuarioEmpresaService.MENSAJE_PASSWORD_INSEGURA);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void rechazaPasswordsDeMasDe72Bytes() {
        UsuarioRegistroRequest request = registroValido();
        request.setPassword("Aa1#" + "x".repeat(69));

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("La contraseña no puede superar los 72 caracteres");
    }

    @Test
    void rechazaUnUsuarioDuplicado() {
        when(usuarioEmpresaRepository.existsByEmail("ana@empresa.com")).thenReturn(true);

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(registroValido()))
                .isInstanceOf(DuplicateUserException.class);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void alActualizarRechazaUnaPasswordInsegura() {
        comoUsuarioPropio();

        assertThatThrownBy(() -> usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO, actualizacion("ana@empresa.com", "debil")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(UsuarioEmpresaService.MENSAJE_PASSWORD_INSEGURA);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void alActualizarSinPasswordNoLaValidaNiLaCambia() throws Exception {
        UsuarioEmpresa existente = comoUsuarioPropio();

        usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO, actualizacion("ana@empresa.com", ""));

        verify(passwordEncoder, never()).encode(any());
        verify(usuarioEmpresaRepository).save(existente);
        assertThat(existente.getPassword()).isEqualTo("hash-actual");
        assertThat(existente.getCargo()).isEqualTo("Analista");
    }

    @Test
    void alActualizarSoloCambiaLosCamposEditables() throws Exception {
        UsuarioEmpresa existente = comoUsuarioPropio();
        when(passwordEncoder.matches(PASSWORD_VALIDA, "hash-actual")).thenReturn(true);

        usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO, conPasswordActual(actualizacion("nueva@empresa.com", null), PASSWORD_VALIDA));

        assertThat(existente.getEmail()).isEqualTo("nueva@empresa.com");
        assertThat(existente.getUserName()).isEqualTo("aperez");
        assertThat(existente.getLegajo()).isEqualTo(1234);
        assertThat(existente.getNombre()).isEqualTo("Ana");
        assertThat(existente.getTokensValidosDesde()).isNull();
    }

    @Test
    void cambiarLaPasswordRevocaLosTokensAnteriores() throws Exception {
        UsuarioEmpresa existente = comoUsuarioPropio();
        when(passwordEncoder.matches(PASSWORD_VALIDA, "hash-actual")).thenReturn(true);
        when(passwordEncoder.encode("Nueva#2026")).thenReturn("hash-nuevo");

        usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO, conPasswordActual(actualizacion("ana@empresa.com", "Nueva#2026"), PASSWORD_VALIDA));

        assertThat(existente.getPassword()).isEqualTo("hash-nuevo");
        assertThat(existente.getTokensValidosDesde()).isNotNull();
    }

    @Test
    void cambiarElEmailOLaPasswordExigeLaPasswordActual() {
        comoUsuarioPropio();

        for (UsuarioActualizarRequest request : List.of(
                actualizacion("nueva@empresa.com", null), actualizacion("ana@empresa.com", "Nueva#2026"))) {
            assertThatThrownBy(() -> usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO, request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage(UsuarioEmpresaService.MENSAJE_PASSWORD_ACTUAL_REQUERIDA);
        }
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void variosIntentosConLaPasswordActualIncorrectaSeBloquean() {
        comoUsuarioPropio();
        UsuarioActualizarRequest request = conPasswordActual(actualizacion("nueva@empresa.com", null), "incorrecta");

        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO, request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage(UsuarioEmpresaService.MENSAJE_PASSWORD_ACTUAL_INCORRECTA);
        }
        assertThatThrownBy(() -> usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO, request))
                .isInstanceOf(TooManyRequestsException.class);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void unDuplicadoSimultaneoSeInformaComoDuplicado() {
        when(usuarioEmpresaRepository.save(any())).thenThrow(new DataIntegrityViolationException("uk_usuario_email"));

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(registroValido()))
                .isInstanceOf(DuplicateUserException.class);
    }

    @Test
    void alActualizarRechazaUnEmailDeOtroUsuario() {
        comoUsuarioPropio();
        when(passwordEncoder.matches(PASSWORD_VALIDA, "hash-actual")).thenReturn(true);
        when(usuarioEmpresaRepository.existsByEmail("otro@empresa.com")).thenReturn(true);

        assertThatThrownBy(() -> usuarioEmpresaService.updateUsuarioEmpresa(ID_PROPIO,
                conPasswordActual(actualizacion("otro@empresa.com", null), PASSWORD_VALIDA)))
                .isInstanceOf(DuplicateUserException.class);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void noPermiteActualizarAOtroUsuario() {
        when(usuarioActual.id()).thenReturn(ID_PROPIO);

        assertThatThrownBy(() -> usuarioEmpresaService.updateUsuarioEmpresa(ID_AJENO, actualizacion("x@empresa.com", PASSWORD_VALIDA)))
                .isInstanceOf(ForbiddenException.class);
        verify(usuarioEmpresaRepository, never()).findById(any());
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void noPermiteVerElPerfilDeOtroUsuario() {
        when(usuarioActual.id()).thenReturn(ID_PROPIO);

        assertThatThrownBy(() -> usuarioEmpresaService.getUsuarioEmpresaById(ID_AJENO))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void noPermiteBorrarAOtroUsuario() {
        when(usuarioActual.id()).thenReturn(ID_PROPIO);

        assertThatThrownBy(() -> usuarioEmpresaService.deleteUsuarioEmpresa(ID_AJENO))
                .isInstanceOf(ForbiddenException.class);
        verify(usuarioEmpresaRepository, never()).delete(any());
    }

    @Test
    void alBorrarseAsiMismoProgramaElBorradoDeTodosLosArchivosDeLaCascada() throws Exception {
        UsuarioEmpresa usuario = comoUsuarioPropio();
        usuario.setFotoPerfil("3f2b8c1e-7a4d-4e9b-9c1a-0b2d3e4f5a6b.png");

        Requerimiento emitido = requerimiento(10L, "emitido.pdf");
        Requerimiento asignado = requerimiento(11L, "asignado.pdf");
        Comentario enRequerimientoPropio = comentario(20L, "en-propio.pdf");
        Comentario enRequerimientoAjeno = comentario(21L, "en-ajeno.pdf");
        emitido.getComentarios().add(enRequerimientoPropio);
        usuario.getRequerimientosEmitidos().add(emitido);
        usuario.getRequerimientosPropietario().add(asignado);
        usuario.getRequerimientosPropietario().add(emitido);
        usuario.getComentarios().add(enRequerimientoPropio);
        usuario.getComentarios().add(enRequerimientoAjeno);

        usuarioEmpresaService.deleteUsuarioEmpresa(ID_PROPIO);

        InOrder orden = inOrder(gestionArchivosService, usuarioEmpresaRepository);
        orden.verify(gestionArchivosService).eliminar(CarpetaArchivos.FOTOS, "3f2b8c1e-7a4d-4e9b-9c1a-0b2d3e4f5a6b.png");
        orden.verify(gestionArchivosService).eliminar(CarpetaArchivos.REQUERIMIENTOS, "emitido.pdf");
        orden.verify(gestionArchivosService).eliminar(CarpetaArchivos.REQUERIMIENTOS, "asignado.pdf");
        orden.verify(gestionArchivosService).eliminar(CarpetaArchivos.COMENTARIOS, "en-propio.pdf");
        orden.verify(gestionArchivosService).eliminar(CarpetaArchivos.COMENTARIOS, "en-ajeno.pdf");
        orden.verify(usuarioEmpresaRepository).delete(usuario);
        verifyNoMoreInteractions(gestionArchivosService);
    }

    @Test
    void cambiarLaFotoProgramaElBorradoDeLaAnteriorEnSuCarpeta() throws Exception {
        UsuarioEmpresa usuario = comoUsuarioPropio();
        usuario.setFotoPerfil("3f2b8c1e-7a4d-4e9b-9c1a-0b2d3e4f5a6b-yo.png");
        MockMultipartFile foto = new MockMultipartFile("archivo", "yo.png", "image/png", new byte[] { 1 });
        when(gestionArchivosService.guardar(foto, CarpetaArchivos.FOTOS, FormatoArchivo.IMAGENES))
                .thenReturn(new ArchivoGuardado("yo.png", "nueva.png"));
        when(usuarioEmpresaRepository.save(usuario)).thenReturn(usuario);

        usuarioEmpresaService.actualizarFotoPerfil(ID_PROPIO, foto);

        assertThat(usuario.getFotoPerfil()).isEqualTo("nueva.png");
        verify(gestionArchivosService).eliminar(CarpetaArchivos.REQUERIMIENTOS, "3f2b8c1e-7a4d-4e9b-9c1a-0b2d3e4f5a6b-yo.png");
    }

    @Test
    void noPermiteCambiarLaFotoDeOtroUsuario() {
        when(usuarioActual.id()).thenReturn(ID_PROPIO);

        assertThatThrownBy(() -> usuarioEmpresaService.actualizarFotoPerfil(ID_AJENO, null))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void elListadoDeUsuariosSoloExponeElResumen() {
        UsuarioEmpresa usuario = usuarioExistente();
        UsuarioResumenDTO resumen = new UsuarioResumenDTO();
        when(usuarioEmpresaRepository.findAll()).thenReturn(List.of(usuario));
        when(usuarioEmpresaMapper.toResumen(usuario)).thenReturn(resumen);

        assertThat(usuarioEmpresaService.getUsuarioEmpresas()).containsExactly(resumen);
    }
}
