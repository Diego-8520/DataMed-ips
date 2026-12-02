package com.clinica.medica.infrastructure.adapters.output.persistence;

import com.clinica.medica.application.ports.output.EpsRepositoryPort;
import com.clinica.medica.domain.model.Eps;
import com.clinica.medica.infrastructure.adapters.output.persistence.entities.EpsEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(EpsPersistenceAdapterCacheTest.Config.class)
class EpsPersistenceAdapterCacheTest {

    @Configuration
    @EnableCaching
    static class Config {
        @Bean
        EpsJpaRepository epsJpaRepository() {
            return mock(EpsJpaRepository.class);
        }

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager();
        }

        @Bean
        EpsPersistenceAdapter epsPersistenceAdapter(EpsJpaRepository repository) {
            return new EpsPersistenceAdapter(repository);
        }
    }

    @Autowired
    private EpsRepositoryPort adapter;

    @Autowired
    private EpsJpaRepository jpaRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void limpiar() {
        reset(jpaRepository);
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
        when(jpaRepository.findAllByActivoTrue())
                .thenReturn(List.of(new EpsEntity(1L, "900123456", "Sanitas", true)));
    }

    @Test
    void laSegundaConsultaSeSirveDesdeLaCache() {
        List<Eps> primera = adapter.listarActivas();
        List<Eps> segunda = adapter.listarActivas();

        assertThat(segunda).isEqualTo(primera);
        verify(jpaRepository, times(1)).findAllByActivoTrue();
    }

    @Test
    void guardarInvalidaLaCache() {
        when(jpaRepository.save(any())).thenReturn(new EpsEntity(2L, "800987654", "Sura", true));

        adapter.listarActivas();
        adapter.guardar(new Eps(null, "800987654", "Sura", true));
        adapter.listarActivas();

        verify(jpaRepository, times(2)).findAllByActivoTrue();
    }
}
