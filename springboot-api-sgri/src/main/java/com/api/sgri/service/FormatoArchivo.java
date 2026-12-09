package com.api.sgri.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.MediaType;

public enum FormatoArchivo {

    PDF("application/pdf", firma(0x25, 0x50, 0x44, 0x46, 0x2D), "pdf"),
    DOC("application/msword", firma(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1), "doc"),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document", firma(0x50, 0x4B, 0x03, 0x04), "docx"),
    XLS("application/vnd.ms-excel", firma(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1), "xls"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", firma(0x50, 0x4B, 0x03, 0x04), "xlsx"),
    JPG("image/jpeg", firma(0xFF, 0xD8, 0xFF), "jpg", "jpeg"),
    PNG("image/png", firma(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A), "png");

    public static final Set<FormatoArchivo> ADJUNTOS = Collections.unmodifiableSet(EnumSet.of(PDF, DOC, DOCX, XLS, XLSX));
    public static final Set<FormatoArchivo> IMAGENES = Collections.unmodifiableSet(EnumSet.of(JPG, PNG));

    static final int BYTES_FIRMA = 8;

    private final MediaType tipo;
    private final byte[] firma;
    private final List<String> extensiones;

    FormatoArchivo(String tipo, byte[] firma, String... extensiones) {
        this.tipo = MediaType.parseMediaType(tipo);
        this.firma = firma;
        this.extensiones = List.of(extensiones);
    }

    public MediaType tipo() {
        return tipo;
    }

    public String extension() {
        return extensiones.get(0);
    }

    public boolean coincideFirma(byte[] inicio) {
        return inicio.length >= firma.length && Arrays.equals(inicio, 0, firma.length, firma, 0, firma.length);
    }

    public static Optional<FormatoArchivo> desdeNombre(String nombre) {
        int punto = nombre.lastIndexOf('.');
        if (punto < 0) {
            return Optional.empty();
        }
        String extension = nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(formato -> formato.extensiones.contains(extension))
                .findFirst();
    }

    private static byte[] firma(int... valores) {
        byte[] bytes = new byte[valores.length];
        for (int i = 0; i < valores.length; i++) {
            bytes[i] = (byte) valores[i];
        }
        return bytes;
    }
}
