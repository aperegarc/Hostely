package com.platform.ops;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/** Un job programado que falla (recordatorios, caducidad, informe) también avisa por correo. */
@Configuration
public class SchedulingAlertsConfig {

    private static final Logger log = LoggerFactory.getLogger(SchedulingAlertsConfig.class);

    @Bean
    public ThreadPoolTaskScheduler taskScheduler(OpsAlertService opsAlertService) {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2);
        scheduler.setThreadNamePrefix("jobs-");
        scheduler.setErrorHandler(error -> {
            log.error("Falló una tarea programada", error);
            opsAlertService.reportError("tarea programada", error);
        });
        return scheduler;
    }
}
