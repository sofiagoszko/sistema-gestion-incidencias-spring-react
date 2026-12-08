package com.api.sgri.dto;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

public record ArchivoDescarga(Resource contenido, String nombre, MediaType tipo) {
}
