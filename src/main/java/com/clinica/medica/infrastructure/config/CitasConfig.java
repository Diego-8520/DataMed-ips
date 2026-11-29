package com.clinica.medica.infrastructure.config;

import com.clinica.medica.domain.model.HorarioAtencion;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableConfigurationProperties(CitasProperties.class)
public class CitasConfig {

    @Bean
    public HorarioAtencion horarioAtencion(CitasProperties props) {
        return new HorarioAtencion(props.dias(), props.horaInicio(), props.horaFin(), props.duracionMinutos());
    }

    @Bean
    public Clock relojCitas(CitasProperties props) {
        return Clock.system(ZoneId.of(props.zona()));
    }
}
