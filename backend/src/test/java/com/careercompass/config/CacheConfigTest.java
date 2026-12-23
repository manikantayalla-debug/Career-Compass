package com.careercompass.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;

class CacheConfigTest {

    @Test
    void createsExpectedCaffeineCaches() {
        CacheConfig config = new CacheConfig();
        CacheManager manager = config.cacheManager();

        assertNotNull(manager.getCache(CacheConfig.CAREERS_CACHE));
        assertNotNull(manager.getCache(CacheConfig.USER_SELECTION_CACHE));
        assertNotNull(manager.getCache(CacheConfig.SKILL_GAP_SUMMARY_CACHE));
        assertNotNull(manager.getCache(CacheConfig.DASHBOARD_CACHE));
        assertEquals(4, manager.getCacheNames().size());
    }
}
