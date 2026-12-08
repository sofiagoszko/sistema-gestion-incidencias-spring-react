package com.api.sgri.service;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.model.ArchivoAdjunto;
import com.api.sgri.model.CarpetaArchivos;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.repository.ArchivoAdjuntoRepository;
import com.api.sgri.service.AlmacenamientoArchivosService.ArchivoGuardado;

@Service
public class ArchivoAdjuntoService {

    @Autowired
    private ArchivoAdjuntoRepository archivoAdjuntoRepository;

    @Autowired
    private GestionArchivosService gestionArchivosService;

    public ArchivoAdjunto crear(MultipartFile archivo, Requerimiento requerimiento) throws IOException, BadRequestException {
        ArchivoGuardado guardado = gestionArchivosService.guardar(archivo, CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS);
        ArchivoAdjunto archivoAdjunto = new ArchivoAdjunto();
        archivoAdjunto.setNombre(guardado.nombre());
        archivoAdjunto.setRuta(guardado.ruta());
        archivoAdjunto.setRequerimiento(requerimiento);
        return archivoAdjunto;
    }

    public List<ArchivoAdjunto> getArchivosAdjuntosByRequerimientoId(Long requerimientoID) {
        return archivoAdjuntoRepository.findByRequerimiento_Id(requerimientoID);
    }

    public ArchivoAdjunto obtenerDeRequerimiento(Long archivoId, Long requerimientoId) throws NotFoundException {
        return archivoAdjuntoRepository.findByIdAndRequerimiento_Id(archivoId, requerimientoId)
                .orElseThrow(() -> new NotFoundException("Archivo no encontrado"));
    }

    public ArchivoDescarga descargar(ArchivoAdjunto archivoAdjunto) throws NotFoundException {
        return gestionArchivosService.leer(CarpetaArchivos.REQUERIMIENTOS, archivoAdjunto.getRuta(), archivoAdjunto.getNombre());
    }

    public ArchivoAdjunto eliminar(ArchivoAdjunto archivoAdjunto) {
        archivoAdjunto.getRequerimiento().getArchivosAdjuntos()
                .removeIf(existente -> existente.getId().equals(archivoAdjunto.getId()));
        archivoAdjuntoRepository.delete(archivoAdjunto);
        gestionArchivosService.eliminar(CarpetaArchivos.REQUERIMIENTOS, archivoAdjunto.getRuta());
        return archivoAdjunto;
    }
}
