package com.smartwallet.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Proxies an upstream exchange-rate API and caches responses in memory for a
 * configurable TTL (default 12h). This keeps us well within the free tier of
 * the upstream provider and shields the API key, which never reaches the app.
 */
@Service
public class ExchangeRateService {

    private final RestTemplate http = new RestTemplate();

    @Value("${rates.upstream-url:https://open.er-api.com/v6/latest/}")
    private String upstreamBase;

    @Value("${rates.cache-ttl-ms:43200000}") // 12 hours
    private long ttlMs;

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public Map<String, Object> getRates(String base) {
        String key = base.toUpperCase();
        CacheEntry entry = cache.get(key);
        long now = System.currentTimeMillis();
        if (entry != null && (now - entry.fetchedAt) < ttlMs) {
            return entry.payload;
        }
        Map<String, Object> response = http.getForObject(upstreamBase + key, Map.class);
        if (response != null) {
            cache.put(key, new CacheEntry(response, now));
            return response;
        }
        // Serve stale data if upstream is briefly unavailable.
        return entry != null ? entry.payload : Map.of("base", key, "rates", Map.of());
    }

    private record CacheEntry(Map<String, Object> payload, long fetchedAt) {}
}
