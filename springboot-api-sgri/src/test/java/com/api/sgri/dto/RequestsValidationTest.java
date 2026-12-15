package com.api.sgri.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.api.sgri.config.Constantes;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class RequestsValidationTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        fabrica.close();
    }

    private Set<String> mensajes(Object request) {
        return validador.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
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
        request.setPassword("Segura#2026");
        return request;
    }

    private RequerimientoCrearRequest altaValida() {
        RequerimientoCrearRequest request = new RequerimientoCrearRequest();
        request.setAsunto("Falla de impresora");
        request.setPrioridad("Alta");
        request.setCategoriaTipo("Hardware");
        request.setTipoRequerimiento(1L);
        return request;
    }

    @Test
    void aceptaUnRegistroValido() {
        assertThat(mensajes(registroValido())).isEmpty();
    }

    @Test
    void rechazaCamposObligatoriosVacios() {
        UsuarioRegistroRequest request = registroValido();
        request.setNombre("   ");
        request.setLegajo(null);

        assertThat(mensajes(request)).containsExactly(UsuarioRegistroRequest.CAMPOS_OBLIGATORIOS);
    }

    @ParameterizedTest
    @ValueSource(strings = { "ana-empresa.com", "ana@empresa", "ana @empresa.com", "@empresa.com" })
    void rechazaEmailsConFormatoInvalido(String email) {
        UsuarioRegistroRequest request = registroValido();
        request.setEmail(email);

        assertThat(mensajes(request)).containsExactly(UsuarioRegistroRequest.MENSAJE_EMAIL_INVALIDO);
    }

    @Test
    void unEmailEnormeSeRechazaSinConsumirCpu() {
        UsuarioRegistroRequest request = registroValido();
        request.setEmail("a@" + ".".repeat(100_000) + "@");

        assertThat(assertTimeoutPreemptively(Duration.ofSeconds(2), () -> mensajes(request)))
                .containsExactlyInAnyOrder(UsuarioRegistroRequest.MENSAJE_EMAIL_INVALIDO, Constantes.MENSAJE_LONGITUD_MAXIMA);
    }

    @Test
    void elLoginRechazaDatosDemasiadoLargos() {
        String largo = "x".repeat(Constantes.LONGITUD_MAXIMA_TEXTO + 1);

        assertThat(mensajes(new AuthDTO("aperez", "Segura#2026"))).isEmpty();
        assertThat(mensajes(new AuthDTO(largo, "Segura#2026"))).containsExactly(Constantes.MENSAJE_LONGITUD_MAXIMA);
        assertThat(mensajes(new AuthDTO("aperez", largo))).containsExactly(Constantes.MENSAJE_LONGITUD_MAXIMA);
    }

    @Test
    void rechazaLegajoNoPositivo() {
        UsuarioRegistroRequest request = registroValido();
        request.setLegajo(0);

        assertThat(mensajes(request)).containsExactly("El legajo debe ser un número positivo");
    }

    @Test
    void rechazaTextosDemasiadoLargos() {
        UsuarioRegistroRequest request = registroValido();
        request.setCargo("x".repeat(Constantes.LONGITUD_MAXIMA_TEXTO + 1));

        assertThat(mensajes(request)).containsExactly(Constantes.MENSAJE_LONGITUD_MAXIMA);
    }

    @Test
    void laActualizacionDeUsuarioNoExigePassword() {
        UsuarioActualizarRequest request = new UsuarioActualizarRequest();
        request.setEmail("ana@empresa.com");
        request.setCargo("Gerente");
        request.setDepartamento("Compras");

        assertThat(mensajes(request)).isEmpty();
    }

    @Test
    void aceptaUnAltaDeRequerimientoSinDescripcionNiDestinatario() {
        assertThat(mensajes(altaValida())).isEmpty();
    }

    @Test
    void rechazaUnaPrioridadFueraDeLaLista() {
        RequerimientoCrearRequest request = altaValida();
        request.setPrioridad("Inmediata");

        assertThat(mensajes(request)).containsExactly("La prioridad no es válida");
    }

    @Test
    void rechazaUnAltaSinTipo() {
        RequerimientoCrearRequest request = altaValida();
        request.setTipoRequerimiento(null);

        assertThat(mensajes(request)).containsExactly("El tipo de requerimiento es obligatorio");
    }

    @ParameterizedTest
    @ValueSource(strings = { Constantes.ESTADO_ABIERTO, Constantes.ESTADO_ASIGNADO, Constantes.ESTADO_CERRADO })
    void aceptaLosEstadosValidos(String estado) {
        RequerimientoActualizarRequest request = new RequerimientoActualizarRequest();
        request.setEstado(estado);

        assertThat(mensajes(request)).isEmpty();
    }

    @Test
    void rechazaUnEstadoFueraDeLaLista() {
        RequerimientoActualizarRequest request = new RequerimientoActualizarRequest();
        request.setEstado("Abierto|Cerrado");

        assertThat(mensajes(request)).containsExactly("El estado no es válido");
    }

    @Test
    void aceptaUnFiltroVacioOCompleto() {
        assertThat(mensajes(new FiltroRequerimientos(null, null, null, null, null, null, null, null))).isEmpty();
        assertThat(mensajes(new FiltroRequerimientos(Constantes.ESTADO_CERRADO, "Urgente", 1L, "Hardware", 2L, 3L,
                Instant.parse("2026-12-08T03:00:00Z"), Instant.parse("2026-12-09T03:00:00Z")))).isEmpty();
    }

    @Test
    void rechazaFiltrosConValoresInvalidos() {
        assertThat(mensajes(new FiltroRequerimientos("Pendiente", null, null, null, null, null, null, null)))
                .containsExactly("El estado no es válido");
        assertThat(mensajes(new FiltroRequerimientos(null, "Crítica", null, null, null, null, null, null)))
                .containsExactly("La prioridad no es válida");
        assertThat(mensajes(new FiltroRequerimientos(null, null, 0L, null, -1L, null, null, null)))
                .containsExactlyInAnyOrder("El tipo de requerimiento no es válido", "El emisor no es válido");
        assertThat(mensajes(new FiltroRequerimientos(null, null, null, "x".repeat(Constantes.LONGITUD_MAXIMA_TEXTO + 1), null, null, null, null)))
                .containsExactly(Constantes.MENSAJE_LONGITUD_MAXIMA);
    }

    @Test
    void rechazaUnComentarioVacio() {
        ComentarioCrearRequest request = new ComentarioCrearRequest();
        request.setDescripcion(" ");

        assertThat(mensajes(request)).containsExactly("El comentario no puede estar vacío");
    }
}
