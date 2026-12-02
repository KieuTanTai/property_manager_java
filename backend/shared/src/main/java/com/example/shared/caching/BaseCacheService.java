package com.example.shared.caching;

import com.example.shared.interfaces.caching.IBaseCacheService;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.function.Supplier;

@Component
public class BaseCacheService<T> implements IBaseCacheService<T> {
    private static final String CACHE_NAME = "shared";
    private final Cache cache;
    public BaseCacheService(CacheManager cacheManager) {
        this.cache = cacheManager.getCache(CACHE_NAME);
        if (cache == null) throw new IllegalStateException("Spring cache 'shared' is not configured.");
    }
    @Override public T getOrCreate(String key, Supplier<T> loader) {
        @SuppressWarnings("unchecked") T value = (T) cache.get(key, loader::get);
        return value;
    }
    @Override public List<T> getOrCreateMany(String key, Supplier<List<T>> loader) {
        @SuppressWarnings("unchecked") List<T> value = (List<T>) cache.get(key, loader::get);
        return value;
    }
    @Override public void invalidate(String key) { cache.evict(key); }
}
