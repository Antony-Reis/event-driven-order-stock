package com.antony.orders.infra.cache;

import com.antony.orders.domain.service.dto.StockProductResponseDTO;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, StockProductResponseDTO> stockProductRedisTemplate(
            RedisConnectionFactory connectionFactory,
            ObjectMapper objectMapper
    ) {
        RedisTemplate<String, StockProductResponseDTO> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        StringRedisSerializer keySerializer = new StringRedisSerializer();
        RedisSerializer<StockProductResponseDTO> valueSerializer = new RedisSerializer<>() {
            @Override
            public byte[] serialize(StockProductResponseDTO value) throws SerializationException {
                if (value == null) {
                    return null;
                }
                return objectMapper.writeValueAsBytes(value);
            }

            @Override
            public StockProductResponseDTO deserialize(byte[] bytes) throws SerializationException {
                if (bytes == null || bytes.length == 0) {
                    return null;
                }
                return objectMapper.readValue(bytes, StockProductResponseDTO.class);
            }
        };

        template.setKeySerializer(keySerializer);
        template.setHashKeySerializer(keySerializer);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();

        return template;
    }
}
