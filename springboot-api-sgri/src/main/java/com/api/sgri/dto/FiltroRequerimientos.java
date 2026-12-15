package com.api.sgri.dto;

import static com.api.sgri.config.Constantes.ESTADOS_VALIDOS;
import static com.api.sgri.config.Constantes.LONGITUD_MAXIMA_TEXTO;
import static com.api.sgri.config.Constantes.MENSAJE_LONGITUD_MAXIMA;
import static com.api.sgri.config.Constantes.PRIORIDADES_VALIDAS;

import java.time.Instant;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FiltroRequerimientos(
        @Pattern(regexp = ESTADOS_VALIDOS, message = "El estado no es válido") String estado,
        @Pattern(regexp = PRIORIDADES_VALIDAS, message = "La prioridad no es válida") String prioridad,
        @Positive(message = "El tipo de requerimiento no es válido") Long tipo,
        @Size(max = LONGITUD_MAXIMA_TEXTO, message = MENSAJE_LONGITUD_MAXIMA) String categoria,
        @Positive(message = "El emisor no es válido") Long emisor,
        @Positive(message = "El destinatario no es válido") Long destinatario,
        Instant desde,
        Instant hasta) {
}
