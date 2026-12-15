package com.api.sgri.config;

import java.time.Duration;
import java.util.List;

public final class PropiedadesDePrueba {

    public static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres";

    private PropiedadesDePrueba() {
    }

    public static AppProperties crear() {
        return crear(SECRETO, Duration.ofHours(1));
    }

    public static AppProperties crear(String secreto, Duration expiracion) {
        return new AppProperties(
                "http://localhost:8080",
                new AppProperties.Jwt(secreto, expiracion),
                adjuntos("adjuntos", "comentarios", "fotos"),
                new AppProperties.Cors(List.of("http://localhost:5173")),
                new AppProperties.RateLimit(100,
                        limite(3),
                        limite(3),
                        limite(3),
                        limite(3)));
    }

    public static AppProperties conCarpetas(String requerimientos, String comentarios, String fotos) {
        AppProperties base = crear();
        return new AppProperties(base.baseUrl(), base.jwt(), adjuntos(requerimientos, comentarios, fotos), base.cors(), base.rateLimit());
    }

    private static AppProperties.Adjuntos adjuntos(String requerimientos, String comentarios, String fotos) {
        return new AppProperties.Adjuntos(requerimientos, comentarios, fotos, 5,
                new AppProperties.Limpieza(Duration.ofMinutes(10), Duration.ofHours(1)));
    }

    public static AppProperties.Limite limite(int intentos) {
        return new AppProperties.Limite(intentos, Duration.ofMinutes(15));
    }
}
