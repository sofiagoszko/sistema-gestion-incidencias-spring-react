package com.api.sgri.service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

final class FechaHoraServidor {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private FechaHoraServidor() {
    }

    static LocalDateTime ahora() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    static String formatear(LocalDateTime fechaHora) {
        return FORMATO.format(fechaHora);
    }
}
