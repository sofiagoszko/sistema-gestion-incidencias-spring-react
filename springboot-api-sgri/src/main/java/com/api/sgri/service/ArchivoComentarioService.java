package com.api.sgri.service;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.model.ArchivoComentario;
import com.api.sgri.model.CarpetaArchivos;
import com.api.sgri.model.Comentario;
import com.api.sgri.repository.ArchivoComentarioRepository;
import com.api.sgri.service.AlmacenamientoArchivosService.ArchivoGuardado;

@Service
public class ArchivoComentarioService {

    @Autowired
    private ArchivoComentarioRepository archivoComentarioRepository;

    @Autowired
    private GestionArchivosService gestionArchivosService;

    public ArchivoComentario crear(MultipartFile archivo, Comentario comentario) throws IOException, BadRequestException {
        ArchivoGuardado guardado = gestionArchivosService.guardar(archivo, CarpetaArchivos.COMENTARIOS, FormatoArchivo.ADJUNTOS);
        ArchivoComentario archivoComentario = new ArchivoComentario();
        archivoComentario.setNombre(guardado.nombre());
        archivoComentario.setRuta(guardado.ruta());
        archivoComentario.setComentario(comentario);
        return archivoComentario;
    }

    public List<ArchivoComentario> getArchivosAdjuntosByComentarioId(Long comentarioID) {
        return archivoComentarioRepository.findByComentario_Id(comentarioID);
    }

    public ArchivoComentario obtenerDeComentario(Long archivoId, Long comentarioId) throws NotFoundException {
        return archivoComentarioRepository.findByIdAndComentario_Id(archivoId, comentarioId)
                .orElseThrow(() -> new NotFoundException("Archivo no encontrado"));
    }

    public ArchivoDescarga descargar(ArchivoComentario archivoComentario) throws NotFoundException {
        return gestionArchivosService.leer(CarpetaArchivos.COMENTARIOS, archivoComentario.getRuta(), archivoComentario.getNombre());
    }

    public ArchivoComentario eliminar(ArchivoComentario archivoComentario) {
        archivoComentario.getComentario().getArchivosComentario()
                .removeIf(existente -> existente.getId().equals(archivoComentario.getId()));
        archivoComentarioRepository.delete(archivoComentario);
        gestionArchivosService.eliminar(CarpetaArchivos.COMENTARIOS, archivoComentario.getRuta());
        return archivoComentario;
    }
}
