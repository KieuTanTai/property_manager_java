package com.example.shared.caching;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@ConditionalOnClass(CacheManager.class)
@EnableCaching
@Import(BaseCacheService.class)
public class SharedCacheAutoConfiguration { }
