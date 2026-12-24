package com.antony.orders.infra.cache;

import com.antony.orders.domain.service.dto.StockProductResponseDTO;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class StockProductCache {
    private static final String STOCK_KEY_PREFIX = "stock:";
    private static final String PRODUCT_INDEX_PREFIX = "product_stock:";
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    private final RedisTemplate<String, StockProductResponseDTO> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    public StockProductCache(RedisTemplate<String, StockProductResponseDTO> redisTemplate,
                             StringRedisTemplate stringRedisTemplate) {
        this.redisTemplate = redisTemplate;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public StockProductResponseDTO get(String stockId) {
        return redisTemplate.opsForValue().get(stockKey(stockId));
    }

    public void put(StockProductResponseDTO value) {
        if (value == null || value.id() == null) {
            return;
        }
        redisTemplate.opsForValue().set(stockKey(value.id()), value, DEFAULT_TTL);
        if (value.product() != null && value.product().id() != null) {
            stringRedisTemplate.opsForValue().set(productIndexKey(value.product().id()), value.id(), DEFAULT_TTL);
        }
    }

    public void evictByStockId(String stockId) {
        StockProductResponseDTO cached = redisTemplate.opsForValue().get(stockKey(stockId));
        redisTemplate.delete(stockKey(stockId));
        if (cached != null && cached.product() != null && cached.product().id() != null) {
            stringRedisTemplate.delete(productIndexKey(cached.product().id()));
        }
    }

    public void evictByProductId(String productId) {
        String indexKey = productIndexKey(productId);
        String stockId = stringRedisTemplate.opsForValue().get(indexKey);
        if (stockId != null) {
            redisTemplate.delete(stockKey(stockId));
        }
        stringRedisTemplate.delete(indexKey);
    }

    private String stockKey(String stockId) {
        return STOCK_KEY_PREFIX + stockId;
    }

    private String productIndexKey(String productId) {
        return PRODUCT_INDEX_PREFIX + productId;
    }
}
