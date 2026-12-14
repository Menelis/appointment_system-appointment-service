package co.appointment.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import org.springframework.boot.cache.autoconfigure.CacheManagerCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManagerCustomizer<CaffeineCacheManager> cacheManagerCustomizer(
            final AppConfigProperties configProperties) {
        return cacheManager -> {
            configProperties.getCaches().forEach(cache -> {
                boolean recordStats = cache.isRecordStats();
                var caffeineBuilder = Caffeine.newBuilder()
                        .maximumSize(cache.getMaximumSize())
                        .expireAfterWrite(Duration.ofMinutes(cache.getExpireAfterWriteInMinutes()));
                if (recordStats) {
                    caffeineBuilder.recordStats();
                }
                cacheManager.registerCustomCache(cache.getCacheName(), caffeineBuilder.build());
            });
        };
    }
}
