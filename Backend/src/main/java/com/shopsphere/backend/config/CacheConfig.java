package com.shopsphere.backend.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

// Turns on Spring's caching (@Cacheable, @CacheEvict). Redis is the store (see application.properties).
@Configuration
@EnableCaching
public class CacheConfig {
}