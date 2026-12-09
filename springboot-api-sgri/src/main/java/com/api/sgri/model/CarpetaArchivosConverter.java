package com.api.sgri.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class CarpetaArchivosConverter implements AttributeConverter<CarpetaArchivos, String> {

    @Override
    public String convertToDatabaseColumn(CarpetaArchivos carpeta) {
        return carpeta == null ? null : carpeta.name();
    }

    @Override
    public CarpetaArchivos convertToEntityAttribute(String valor) {
        return valor == null ? null : CarpetaArchivos.valueOf(valor);
    }
}
