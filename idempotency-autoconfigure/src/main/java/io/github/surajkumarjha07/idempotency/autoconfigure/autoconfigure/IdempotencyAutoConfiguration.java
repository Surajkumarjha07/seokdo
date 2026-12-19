package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.aspect.IdempotencyAspect;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup.IdempotencyCleanupProperties;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup.IdempotencyCleanupTask;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.key.DefaultKeyResolver;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.serialization.JacksonResponseSerializer;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.InMemoryIdempotencyStore;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.JdbcIdempotencyStore;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.RedisIdempotencyStore;
import io.github.surajkumarjha07.idempotency_core.key.KeyResolver;
import io.github.surajkumarjha07.idempotency_core.serialization.ResponseSerializer;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;
import org.springframework.jdbc.support.JdbcUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;
import java.sql.DatabaseMetaData;
import java.time.Clock;
import java.time.Duration;

@AutoConfiguration
@EnableConfigurationProperties(IdempotencyCleanupProperties.class)
public class IdempotencyAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    Clock idempotencyClock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    KeyResolver idempotencyKeyResolver() {
        return new DefaultKeyResolver();
    }

    @Bean
    @ConditionalOnMissingBean
    ResponseSerializer idempotencyResponseSerializer(ObjectMapper mapper) {
        return new JacksonResponseSerializer(mapper);
    }

    @Bean
    @ConditionalOnMissingBean
    IdempotencyAspect idempotencyAspect(IdempotencyStore store, KeyResolver resolver,
                                        ResponseSerializer serializer) {
        return new IdempotencyAspect(store, resolver, serializer, Duration.ofSeconds(60));
    }

    @Bean
    @ConditionalOnMissingBean(IdempotencyStore.class)
    @ConditionalOnProperty(name = "idempotency.store", havingValue = "in-memory", matchIfMissing = true)
    IdempotencyStore memoryStore(Clock clock) {
        return new InMemoryIdempotencyStore(clock);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(StringRedisTemplate.class)
    @ConditionalOnProperty(name = "idempotency.store", havingValue = "redis")
    static class RedisStoreConfiguration {
        @Bean
        @ConditionalOnMissingBean(IdempotencyStore.class)
        IdempotencyStore redisStore(
                StringRedisTemplate redisTemplate,
                ObjectMapper mapper,
                Clock clock
        ) {
            return new RedisIdempotencyStore(redisTemplate, mapper, clock);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(DataSource.class)
    @ConditionalOnProperty(name = "idempotency.store", havingValue = "jdbc")
    static class JdbcStoreConfiguration {
        @Bean
        @ConditionalOnProperty(name = "idempotency.jdbc.initialize-schema", havingValue = "true")
        InitializingBean idempotencySchemaInitializer(DataSource dataSource) {
            return () -> {
                String product = JdbcUtils.extractDatabaseMetaData(dataSource,
                        DatabaseMetaData::getDatabaseProductName).toLowerCase();
                String file = product.contains("mysql") ? "mysql"
                        : product.contains("postgres") ? "postgresql"
                        : product.contains("h2") ? "h2" : null;

                if (file == null) {
                    throw new IllegalArgumentException("No bundled idempotency schema for database '" + product
                            + "'. Create the table yourself (see the README).");
                }

                var populator = new ResourceDatabasePopulator(
                        new ClassPathResource("idempotency/schema-" + file + ".sql")
                );

                populator.execute(dataSource);
            };
        }

        @Bean
        @ConditionalOnMissingBean(IdempotencyStore.class)
        IdempotencyStore jdbcStore(JdbcTemplate template, Clock clock) {
            return new JdbcIdempotencyStore(template, clock, "idempotency_record");
        }
    }

    @Bean
    @ConditionalOnProperty(prefix = "idempotency.cleanup", name = "enabled", havingValue = "true")
    @ConditionalOnExpression("'${idempotency.store:in-memory}' != 'redis'")
    IdempotencyCleanupTask idempotencyCleanupTask(IdempotencyStore store,
                                                  IdempotencyCleanupProperties props) {
        return new IdempotencyCleanupTask(store, props);
    }
}
