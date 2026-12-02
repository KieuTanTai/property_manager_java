package com.example.shared.interfaces.caching;

import java.util.List;
import java.util.function.Supplier;

public interface IBaseCacheService<T> {

    T getOrCreate(String key, Supplier<T> loader);

    List<T> getOrCreateMany(String key, Supplier<List<T>> loader);

    void invalidate(String key);
}
