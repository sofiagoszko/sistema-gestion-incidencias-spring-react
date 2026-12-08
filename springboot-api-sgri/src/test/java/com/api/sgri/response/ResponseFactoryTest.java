package com.api.sgri.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.api.sgri.dto.ArchivoDescarga;

class ResponseFactoryTest {

    private final ResponseFactory responseFactory = new ResponseFactory();

    private ResponseEntity<Resource> descargar(String nombre) {
        Resource contenido = new ByteArrayResource("%PDF-1.7".getBytes(StandardCharsets.US_ASCII));
        return responseFactory.archivo(new ArchivoDescarga(contenido, nombre, MediaType.APPLICATION_PDF));
    }

    @Test
    void sirveElArchivoComoAdjuntoConElTipoDeLaWhitelist() {
        ResponseEntity<Resource> respuesta = descargar("Informe año \"final\".pdf");

        ContentDisposition disposicion = respuesta.getHeaders().getContentDisposition();
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(disposicion.isAttachment()).isTrue();
        assertThat(disposicion.getFilename()).isEqualTo("Informe año \"final\".pdf");
    }

    @Test
    void elNombreNoPuedeInyectarHeaders() {
        ResponseEntity<Resource> respuesta = descargar("a.pdf\r\nSet-Cookie: sesion=robada");

        assertThat(respuesta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .startsWith("attachment;")
                .doesNotContain("\r", "\n");
        assertThat(respuesta.getHeaders().containsKey(HttpHeaders.SET_COOKIE)).isFalse();
    }
}
