package com.api.sgri.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import com.api.sgri.service.GestionArchivosService;

@Configuration
@EnableScheduling
public class ProgramacionConfig implements SchedulingConfigurer {

    @Autowired
    private AppProperties appProperties;

    @Autowired
    private GestionArchivosService gestionArchivosService;

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(gestionArchivosService::limpiarPendientes,
                appProperties.adjuntos().limpieza().intervalo());
    }
}
