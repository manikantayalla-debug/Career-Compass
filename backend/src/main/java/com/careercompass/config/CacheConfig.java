package com.careercompass.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CAREERS_CACHE = "careers";
    public static final String USER_SELECTION_CACHE = "userSelection";
    public static final String SKILL_GAP_SUMMARY_CACHE = "skillGapSummary";
    public static final String DASHBOARD_CACHE = "dashboard";

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                buildCache(CAREERS_CACHE, 15, 20),
                buildCache(USER_SELECTION_CACHE, 5, 500),
                buildCache(SKILL_GAP_SUMMARY_CACHE, 5, 500),
                buildCache(DASHBOARD_CACHE, 5, 500)));
        manager.initializeCaches();
        return manager;
    }

    private CaffeineCache buildCache(String name, long ttlMinutes, long maxSize) {
        return new CaffeineCache(
                name,
                Caffeine.newBuilder()
                        .expireAfterWrite(ttlMinutes, TimeUnit.MINUTES)
                        .maximumSize(maxSize)
                        .build());
    }
}
