package com.api.sgri.service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.config.AppProperties;
import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.model.ArchivoPendiente;
import com.api.sgri.model.CarpetaArchivos;
import com.api.sgri.repository.ArchivoPendienteRepository;
import com.api.sgri.service.AlmacenamientoArchivosService.ArchivoGuardado;

import jakarta.annotation.PostConstruct;

@Service
public class GestionArchivosService {

    private static final Logger log = LoggerFactory.getLogger(GestionArchivosService.class);

    @Autowired
    private AlmacenamientoArchivosService almacenamientoArchivosService;

    @Autowired
    private ArchivoPendienteRepository archivoPendienteRepository;

    @Autowired
    private AppProperties appProperties;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transaccionPropia;

    @PostConstruct
    void crearTransaccionPropia() {
        transaccionPropia = new TransactionTemplate(transactionManager);
        transaccionPropia.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public ArchivoGuardado guardar(MultipartFile archivo, CarpetaArchivos carpeta, Set<FormatoArchivo> permitidos)
            throws IOException, BadRequestException {
        ArchivoGuardado guardado = almacenamientoArchivosService.validar(archivo, permitidos);
        Long pendienteId = transaccionPropia.execute(
                estado -> archivoPendienteRepository.save(new ArchivoPendiente(carpeta, guardado.ruta())).getId());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado != STATUS_COMMITTED) {
                    descartar(carpeta, guardado.ruta(), pendienteId);
                }
            }
        });

        almacenamientoArchivosService.escribir(archivo, directorio(carpeta), guardado.ruta());
        if (archivoPendienteRepository.eliminarPorId(pendienteId) != 1) {
            throw new IllegalStateException("No se encontró el registro pendiente del archivo " + guardado.ruta());
        }
        return guardado;
    }

    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void eliminar(CarpetaArchivos carpeta, String ruta) {
        Long pendienteId = archivoPendienteRepository.save(new ArchivoPendiente(carpeta, ruta)).getId();

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                descartar(carpeta, ruta, pendienteId);
            }
        });
    }

    public ArchivoDescarga leer(CarpetaArchivos carpeta, String ruta, String nombre) throws NotFoundException {
        return almacenamientoArchivosService.leer(directorio(carpeta), ruta, nombre);
    }

    public void limpiarPendientes() {
        Instant limite = Instant.now().minus(appProperties.adjuntos().limpieza().antiguedadMinima());
        Long ultimoId = 0L;
        List<ArchivoPendiente> lote;
        do {
            lote = archivoPendienteRepository.findTop100ByRegistradoBeforeAndIdGreaterThanOrderByIdAsc(limite, ultimoId);
            for (ArchivoPendiente pendiente : lote) {
                if (almacenamientoArchivosService.eliminar(directorio(pendiente.getCarpeta()), pendiente.getRuta())) {
                    archivoPendienteRepository.eliminarPorId(pendiente.getId());
                }
                ultimoId = pendiente.getId();
            }
        } while (!lote.isEmpty());
    }

    private void descartar(CarpetaArchivos carpeta, String ruta, Long pendienteId) {
        try {
            if (almacenamientoArchivosService.eliminar(directorio(carpeta), ruta)) {
                transaccionPropia.executeWithoutResult(estado -> archivoPendienteRepository.eliminarPorId(pendienteId));
            }
        } catch (RuntimeException e) {
            log.warn("No se pudo descartar el archivo pendiente {}; queda para la limpieza periódica", pendienteId, e);
        }
    }

    private String directorio(CarpetaArchivos carpeta) {
        AppProperties.Adjuntos adjuntos = appProperties.adjuntos();
        return switch (carpeta) {
            case REQUERIMIENTOS -> adjuntos.rutaRequerimientos();
            case COMENTARIOS -> adjuntos.rutaComentarios();
            case FOTOS -> adjuntos.rutaFotos();
        };
    }
}
