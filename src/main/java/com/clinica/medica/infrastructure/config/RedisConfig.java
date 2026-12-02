package com.clinica.medica.infrastructure.config;

import com.clinica.medica.domain.model.Eps;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

/**
 * Configuración de la caché distribuida en Redis.
 * <p>
 * {@link EnableCaching} activa el soporte de {@code @Cacheable}/{@code @CacheEvict};
 * sin esta anotación Spring ignora las anotaciones de caché.
 * <p>
 * Cada caché usa un serializador JSON tipado, de modo que los {@code record} del dominio
 * se leen de vuelta sin depender de información de tipo polimórfica.
 */
@Configuration
@EnableCaching
public class RedisConfig {
    public static final String EPS_CACHE = "eps_cache";

    @Bean
    RedisCacheConfiguration redisCacheConfiguration(
            @Value("${app.cache.redis.ttl-ms:900000}") long ttlMs) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMillis(ttlMs))
                .disableCachingNullValues();
    }

    @Bean
    RedisCacheManagerBuilderCustomizer epsCacheCustomizer(RedisCacheConfiguration base) {
        return builder -> builder.withCacheConfiguration(EPS_CACHE,
                base.serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(listaEpsSerializer())));
    }

    static RedisSerializer<List<Eps>> listaEpsSerializer() {
        JsonMapper mapper = JsonMapper.builder().build();
        JavaType tipo = mapper.getTypeFactory().constructCollectionType(List.class, Eps.class);
        return new JacksonJsonRedisSerializer<>(mapper, tipo);
    }
}
