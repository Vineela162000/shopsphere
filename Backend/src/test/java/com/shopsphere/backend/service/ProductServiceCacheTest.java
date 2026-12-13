package com.shopsphere.backend.service;

import com.shopsphere.backend.entity.Product;
import com.shopsphere.backend.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Proves @Cacheable works: two lookups, but the database is asked only once.
// "simple" cache = an in-memory cache just for this test, so it runs without Redis (e.g. in CI).
@SpringBootTest(properties = "spring.cache.type=simple")
class ProductServiceCacheTest {

    // The pretend database (Mockito mock). Spring uses it instead of the real repository.
    @MockitoBean
    private ProductRepository productRepository;

    @Autowired private ProductService productService;
    @Autowired private CacheManager cacheManager;

    @Test
    void secondLookupComesFromTheCache() {
        cacheManager.getCache("products").clear();   // start with an empty fridge

        // Tell the pretend database what to say for saree #5
        Product saree = new Product();
        saree.setName("Test Kanjivaram");
        saree.setPrice(new BigDecimal("100.00"));
        saree.setStock(3);
        when(productRepository.findById(5L)).thenReturn(Optional.of(saree));

        // Ask for saree #5 twice
        productService.getProductById(5L);   // miss → asks the database
        productService.getProductById(5L);   // hit  → comes from the cache

        // The database was asked only ONCE
        verify(productRepository, times(1)).findById(5L);
    }
}