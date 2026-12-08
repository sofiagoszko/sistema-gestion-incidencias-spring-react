package com.api.sgri.response;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.api.sgri.dto.ArchivoDescarga;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

@Component
public class ResponseFactory {

    private static final String ESTADO_EXITO = "Success";
    private static final String ESTADO_ERROR = "Error";

    @Autowired
    private ObjectMapper objectMapper;

    public ResponseEntity<Object> ok(String mensaje, Object data) {
        return exito(HttpStatus.OK, mensaje, data);
    }

    public ResponseEntity<Object> created(String mensaje, Object data) {
        return exito(HttpStatus.CREATED, mensaje, data);
    }

    public ResponseEntity<Resource> archivo(ArchivoDescarga archivo) {
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(archivo.nombre(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(archivo.tipo())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .body(archivo.contenido());
    }

    public ResponseEntity<Object> badRequest(String message) {
        return error(HttpStatus.BAD_REQUEST, "peticion no valida", message);
    }

    public ResponseEntity<Object> errorNotFound(String message) {
        return error(HttpStatus.NOT_FOUND, "recurso no encontrado", message);
    }

    public ResponseEntity<Object> unauthorizedError() {
        return error(HttpStatus.UNAUTHORIZED, "credenciales no validas",
                "Por favor, verifica tus credenciales y vuelve a intentarlo");
    }

    public ResponseEntity<Object> sesionInvalida() {
        return error(HttpStatus.UNAUTHORIZED, "token invalido o expirado",
                "Tu sesión no es válida o expiró. Por favor, inicia sesión nuevamente");
    }

    public ResponseEntity<Object> duplicateUserError() {
        return error(HttpStatus.CONFLICT, "nombre de usuario, legajo o mail repetidos",
                "Ya existe un usuario registrado con ese nombre de usuario, email o legajo");
    }

    public ResponseEntity<Object> errorForbidden() {
        return error(HttpStatus.FORBIDDEN, "acceso denegado",
                "No tenés permiso para acceder a este recurso");
    }

    public ResponseEntity<Object> archivoDemasiadoGrande() {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "archivo demasiado grande",
                "El archivo supera el tamaño máximo permitido");
    }

    public ResponseEntity<Object> tooManyRequests(Duration reintentarEn) {
        long segundos = Math.max(1, (reintentarEn.toMillis() + 999) / 1000);
        ResponseEntity<Object> respuesta = error(HttpStatus.TOO_MANY_REQUESTS, "demasiadas solicitudes",
                "Realizaste demasiados intentos. Por favor, espera unos minutos y vuelve a intentarlo");
        return ResponseEntity.status(respuesta.getStatusCode())
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(segundos))
                .body(respuesta.getBody());
    }

    public ResponseEntity<Object> internalServerError() {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "error interno del servidor",
                "El servicio no se encuentra disponible. Por favor, inténtalo más tarde");
    }

    public ResponseEntity<Object> error(HttpStatusCode status, String message, String userFriendlyMessage) {
        HttpBodyResponse data = new HttpBodyResponse.Builder()
                .status(ESTADO_ERROR)
                .statusCode(status.value())
                .message(message)
                .userFriendlyMessage(userFriendlyMessage)
                .build();
        return ResponseEntity.status(status).body(data);
    }

    public void escribir(HttpServletResponse response, ResponseEntity<Object> respuesta) throws IOException {
        response.setStatus(respuesta.getStatusCode().value());
        respuesta.getHeaders().forEach((nombre, valores) -> valores.forEach(valor -> response.addHeader(nombre, valor)));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), respuesta.getBody());
    }

    private ResponseEntity<Object> exito(HttpStatus status, String mensaje, Object data) {
        HttpBodyResponse body = new HttpBodyResponse.Builder()
                .status(ESTADO_EXITO)
                .statusCode(status.value())
                .message(mensaje)
                .data(data)
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
