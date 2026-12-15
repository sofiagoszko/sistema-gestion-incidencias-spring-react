package com.api.sgri.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank String baseUrl,
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Adjuntos adjuntos,
        @Valid @NotNull Cors cors,
        @Valid @NotNull RateLimit rateLimit) {

    public record Jwt(
            @NotBlank @Size(min = 32, message = "debe tener al menos 32 caracteres") String secret,
            @NotNull Duration expiracion) {
    }

    public record Adjuntos(
            @NotBlank String rutaRequerimientos,
            @NotBlank String rutaComentarios,
            @NotBlank String rutaFotos,
            @Positive int maxPorEntidad,
            @Valid @NotNull Limpieza limpieza) {
    }

    public record Limpieza(@NotNull Duration intervalo, @NotNull Duration antiguedadMinima) {
    }

    public record Cors(@NotEmpty List<String> origenesPermitidos) {
    }

    public record RateLimit(
            @Positive int maxClaves,
            @Valid @NotNull Limite loginPorIp,
            @Valid @NotNull Limite loginPorUsuario,
            @Valid @NotNull Limite registroPorIp,
            @Valid @NotNull Limite escriturasPorUsuario) {
    }

    public record Limite(@Positive int intentos, @NotNull Duration ventana) {
    }
}
