package com.api.sgri.exception;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.api.sgri.response.ResponseFactory;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String DATOS_INVALIDOS = "Revisa los datos ingresados";

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Autowired
    private ResponseFactory responseFactory;

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Object> manejarNoEncontrado(NotFoundException e) {
        return responseFactory.errorNotFound(e.getMessage());
    }

    @ExceptionHandler({ BadRequestException.class, ListFullException.class })
    public ResponseEntity<Object> manejarSolicitudInvalida(Exception e) {
        return responseFactory.badRequest(e.getMessage());
    }

    @ExceptionHandler(DuplicateUserException.class)
    public ResponseEntity<Object> manejarUsuarioDuplicado() {
        return responseFactory.duplicateUserError();
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Object> manejarNoAutorizado() {
        return responseFactory.unauthorizedError();
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Object> manejarProhibido() {
        return responseFactory.errorForbidden();
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<Object> manejarDemasiadosIntentos(TooManyRequestsException e) {
        return responseFactory.tooManyRequests(e.getReintentarEn());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> manejarErrorInesperado(Exception e) {
        log.error("Error no controlado", e);
        return responseFactory.internalServerError();
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return responseFactory.badRequest(primerMensaje(ex.getBindingResult().getAllErrors()));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return responseFactory.badRequest(primerMensaje(ex.getAllErrors()));
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return responseFactory.archivoDemasiadoGrande();
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.is5xxServerError()) {
            log.error("Error no controlado", ex);
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> respuesta = respuestaGenerica(statusCode);
        return new ResponseEntity<>(respuesta.getBody(), headers, statusCode);
    }

    private ResponseEntity<Object> respuestaGenerica(HttpStatusCode statusCode) {
        if (statusCode.is5xxServerError()) {
            return responseFactory.internalServerError();
        }
        if (statusCode.isSameCodeAs(HttpStatus.NOT_FOUND)) {
            return responseFactory.errorNotFound("Recurso no encontrado");
        }
        return responseFactory.error(statusCode, "peticion no valida", DATOS_INVALIDOS);
    }

    private static String primerMensaje(List<? extends MessageSourceResolvable> errores) {
        return errores.stream()
                .map(GlobalExceptionHandler::mensajeDe)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(DATOS_INVALIDOS);
    }

    private static String mensajeDe(MessageSourceResolvable error) {
        if (error instanceof FieldError campo && campo.isBindingFailure()) {
            return "El valor de '" + campo.getField() + "' no es válido";
        }
        return error.getDefaultMessage();
    }
}
