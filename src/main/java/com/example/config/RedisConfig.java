package com.example.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

import org.springframework.context.annotation.Profile;

/**
 * Redis 配置：自定义序列化、缓存管理器
 */
@Configuration
@Profile("!test")  // 测试环境由 TestRedisConfig 提供 mock 实现
public class RedisConfig {

    /**
     * RedisTemplate：使用 JSON 序列化，避免二进制乱码
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        // 配置 Jackson 序列化器（支持 LocalDateTime 等 Java 8 时间类型）
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.activateDefaultTyping(
                objectMapper.getPolymorphicTypeValidator(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );

        GenericJackson2JsonRedisSerializer jsonSerializer =
                new GenericJackson2JsonRedisSerializer(objectMapper);

        // Key 用 String，Value 用 JSON
        template.setKeySerializer(StringRedisSerializer.UTF_8);
        template.setValueSerializer(jsonSerializer);
        template.setHashKeySerializer(StringRedisSerializer.UTF_8);
        template.setHashValueSerializer(jsonSerializer);

        template.afterPropertiesSet();
        return template;
    }

    /**
     * CacheManager：支持 @Cacheable / @CacheEvict 注解
     * 默认 TTL 5 分钟，可根据缓存名分别配置
     */
    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        // 创建带 JavaTimeModule 的 ObjectMapper，确保 LocalDateTime 正确序列化/反序列化
        ObjectMapper cacheMapper = new ObjectMapper();
        cacheMapper.registerModule(new JavaTimeModule());
        cacheMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        cacheMapper.activateDefaultTyping(
                cacheMapper.getPolymorphicTypeValidator(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        GenericJackson2JsonRedisSerializer cacheSerializer =
                new GenericJackson2JsonRedisSerializer(cacheMapper);

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(5))
                .serializeKeysWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(StringRedisSerializer.UTF_8))
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair
                                .fromSerializer(cacheSerializer))
                .disableCachingNullValues();

        // 不同缓存名可配置不同 TTL
        return RedisCacheManager.builder(factory)
                .cacheDefaults(defaultConfig)
                // 物种列表缓存 30 分钟（数据变化不频繁）
                .withCacheConfiguration("species",
                        defaultConfig.entryTtl(Duration.ofMinutes(30)))
                // 已发布公告缓存 10 分钟
                .withCacheConfiguration("publishedAnnouncements",
                        defaultConfig.entryTtl(Duration.ofMinutes(10)))
                .build();
    }
}
