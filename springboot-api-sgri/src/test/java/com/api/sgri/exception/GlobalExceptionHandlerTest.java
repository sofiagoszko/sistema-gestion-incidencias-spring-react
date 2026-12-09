package com.api.sgri.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.api.sgri.response.HttpBodyResponse;
import com.api.sgri.response.ResponseFactory;

class GlobalExceptionHandlerTest {

    private static final String DETALLE_INTERNO = "Duplicate entry 'x' for key 'usuario_empresa.email' en C:/app/uploads";

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final WebRequest request = new ServletWebRequest(new MockHttpServletRequest());

    GlobalExceptionHandlerTest() {
        ReflectionTestUtils.setField(handler, "responseFactory", new ResponseFactory());
    }

    @Test
    void noEncontradoDevuelve404ConElMensajeDelServicio() {
        ResponseEntity<Object> respuesta = handler.manejarNoEncontrado(new NotFoundException("Requerimiento no encontrado"));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(cuerpo(respuesta).getUserFriendlyMessage()).isEqualTo("Requerimiento no encontrado");
    }

    @Test
    void solicitudInvalidaYListaLlenaDevuelven400() {
        ResponseEntity<Object> invalida = handler.manejarSolicitudInvalida(new BadRequestException("El email no tiene un formato válido"));
        ResponseEntity<Object> llena = handler.manejarSolicitudInvalida(new ListFullException("No se pueden adjuntar más de 5 archivos por requerimiento"));

        assertThat(invalida.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(cuerpo(invalida).getUserFriendlyMessage()).isEqualTo("El email no tiene un formato válido");
        assertThat(llena.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(cuerpo(llena).getUserFriendlyMessage()).startsWith("No se pueden adjuntar");
    }

    @Test
    void mapeaLasExcepcionesDeSeguridadYDuplicados() {
        assertThat(handler.manejarUsuarioDuplicado().getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(handler.manejarNoAutorizado().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(handler.manejarProhibido().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void demasiadosIntentosDevuelve429ConRetryAfter() {
        ResponseEntity<Object> respuesta = handler.manejarDemasiadosIntentos(
                new TooManyRequestsException(Duration.ofMillis(90_500)));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(respuesta.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("91");
        assertThat(cuerpo(respuesta).getStatusCode()).isEqualTo(429);
    }

    @Test
    void unErrorInesperadoDevuelve500SinDetallesInternos() {
        ResponseEntity<Object> respuesta = handler.manejarErrorInesperado(new IllegalStateException(DETALLE_INTERNO));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(cuerpo(respuesta).getStatusCode()).isEqualTo(500);
        assertSinDetalleInterno(cuerpo(respuesta));
    }

    @Test
    void unaValidacionFallidaDevuelve400ConElMensajeDelCampo() throws Exception {
        BeanPropertyBindingResult resultado = new BeanPropertyBindingResult(new Object(), "usuario");
        resultado.addError(new FieldError("usuario", "email", "El email no tiene un formato válido"));
        MethodParameter parametro = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);

        ResponseEntity<Object> respuesta = handler.handleException(
                new MethodArgumentNotValidException(parametro, resultado), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(cuerpo(respuesta).getUserFriendlyMessage()).isEqualTo("El email no tiene un formato válido");
    }

    @Test
    void unParametroConTipoInvalidoNoExponeElErrorDeConversion() throws Exception {
        BeanPropertyBindingResult resultado = new BeanPropertyBindingResult(new Object(), "filtro");
        resultado.addError(new FieldError("filtro", "tipo", "abc", true, new String[] { "typeMismatch" }, null,
                "Failed to convert property value of type 'java.lang.String' to required type 'java.lang.Long'"));
        MethodParameter parametro = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);

        ResponseEntity<Object> respuesta = handler.handleException(
                new MethodArgumentNotValidException(parametro, resultado), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(cuerpo(respuesta).getUserFriendlyMessage()).isEqualTo("El valor de 'tipo' no es válido");
    }

    @Test
    void unJsonMalformadoDevuelve400ConElFormatoDelProyecto() throws Exception {
        ResponseEntity<Object> respuesta = handler.handleException(
                new HttpMessageNotReadableException(DETALLE_INTERNO, new MockHttpInputMessage(new byte[0])), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(cuerpo(respuesta).getUserFriendlyMessage()).isEqualTo(GlobalExceptionHandler.DATOS_INVALIDOS);
        assertSinDetalleInterno(cuerpo(respuesta));
    }

    @Test
    void unArchivoDemasiadoGrandeDevuelve413() throws Exception {
        ResponseEntity<Object> respuesta = handler.handleException(new MaxUploadSizeExceededException(1024), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(cuerpo(respuesta).getUserFriendlyMessage()).isEqualTo("El archivo supera el tamaño máximo permitido");
    }

    @Test
    void unaRutaInexistenteDevuelve404() throws Exception {
        ResponseEntity<Object> respuesta = handler.handleException(
                new NoResourceFoundException(HttpMethod.GET, "api/no-existe"), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(cuerpo(respuesta).getStatusCode()).isEqualTo(404);
    }

    @Test
    void unMetodoNoSoportadoConservaElHeaderAllow() throws Exception {
        ResponseEntity<Object> respuesta = handler.handleException(
                new HttpRequestMethodNotSupportedException("DELETE", List.of("GET")), request);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(respuesta.getHeaders().getAllow()).containsExactly(HttpMethod.GET);
        assertThat(cuerpo(respuesta).getStatusCode()).isEqualTo(405);
    }

    private static HttpBodyResponse cuerpo(ResponseEntity<Object> respuesta) {
        assertThat(respuesta.getBody()).isInstanceOf(HttpBodyResponse.class);
        return (HttpBodyResponse) respuesta.getBody();
    }

    private static void assertSinDetalleInterno(HttpBodyResponse cuerpo) {
        assertThat(cuerpo.getMessage()).doesNotContain("Duplicate", "uploads");
        assertThat(cuerpo.getUserFriendlyMessage()).doesNotContain("Duplicate", "uploads");
        assertThat(cuerpo.getData()).isNull();
    }
}
