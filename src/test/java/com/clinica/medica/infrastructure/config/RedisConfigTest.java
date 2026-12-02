package com.clinica.medica.infrastructure.config;

import com.clinica.medica.domain.model.Eps;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RedisConfigTest {
    private final RedisConfig config = new RedisConfig();

    @Test
    void habilitaElSoporteDeCache() {
        assertThat(RedisConfig.class.isAnnotationPresent(EnableCaching.class)).isTrue();
    }

    @Test
    void usaElTtlConfigurado() {
        RedisCacheConfiguration cacheConfig = config.redisCacheConfiguration(60_000);

        assertThat(cacheConfig.getTtlFunction().getTimeToLive("clave", List.of()))
                .isEqualTo(Duration.ofMinutes(1));
        assertThat(cacheConfig.getAllowCacheNullValues()).isFalse();
    }

    @Test
    void registraLaCacheDeEpsConSuPropiaConfiguracion() {
        RedisCacheConfiguration base = config.redisCacheConfiguration(60_000);
        RedisCacheManager.RedisCacheManagerBuilder builder = RedisCacheManager.builder();

        config.epsCacheCustomizer(base).customize(builder);

        assertThat(builder.getConfiguredCaches()).contains(RedisConfig.EPS_CACHE);
        assertThat(builder.getCacheConfigurationFor(RedisConfig.EPS_CACHE))
                .hasValueSatisfying(c -> assertThat(c.getTtlFunction().getTimeToLive("k", List.of()))
                        .isEqualTo(Duration.ofMinutes(1)));
    }

    @Test
    void serializaYDeserializaLaListaDeEpsCacheada() {
        RedisSerializer<List<Eps>> serializer = RedisConfig.listaEpsSerializer();
        List<Eps> original = List.of(
                new Eps(1L, "900123456", "Sanitas", true),
                new Eps(2L, "800987654", "Sura", true));

        List<Eps> leido = serializer.deserialize(serializer.serialize(original));

        assertThat(leido).containsExactlyElementsOf(original);
    }
}
