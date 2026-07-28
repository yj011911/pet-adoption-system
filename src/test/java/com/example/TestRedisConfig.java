package com.example;

import com.example.service.JwtBlacklistService;
import com.example.service.LoginRateLimiter;
import com.example.service.EmailService;
import com.example.service.SmsService;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mail.javamail.JavaMailSender;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * 测试环境 Redis 相关 Bean 的 Mock 配置。
 * 由于测试环境排除了 Redis 自动配置，需要手动提供替代实现。
 */
@TestConfiguration
public class TestRedisConfig {

    @Bean
    @Primary
    public RedisTemplate<String, Object> redisTemplate() {
        @SuppressWarnings("unchecked")
        RedisTemplate<String, Object> template = Mockito.mock(RedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, Object> valueOps = Mockito.mock(ValueOperations.class);
        when(template.opsForValue()).thenReturn(valueOps);
        return template;
    }

    @Bean
    @Primary
    public RedisConnectionFactory redisConnectionFactory() {
        return Mockito.mock(RedisConnectionFactory.class);
    }

    /**
     * Mock LoginRateLimiter：默认不锁定，失败后返回剩余 4 次。
     */
    @Bean
    @Primary
    public LoginRateLimiter loginRateLimiter() {
        LoginRateLimiter limiter = Mockito.mock(LoginRateLimiter.class);
        when(limiter.getRemainingLockSeconds(anyString())).thenReturn(0);
        when(limiter.recordFailure(anyString())).thenReturn(4);
        return limiter;
    }

    /**
     * Mock JwtBlacklistService：默认所有 token 都不在黑名单中。
     */
    @Bean
    @Primary
    public JwtBlacklistService jwtBlacklistService() {
        JwtBlacklistService service = Mockito.mock(JwtBlacklistService.class);
        when(service.isBlacklisted(anyString())).thenReturn(false);
        return service;
    }

    /**
     * 测试环境用 ConcurrentHashMap 替代 Redis 缓存，支持 @Cacheable。
     */
    @Bean
    @Primary
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("species", "publishedAnnouncements");
    }

    /**
     * Mock JavaMailSender：EmailService 依赖它，测试环境不真正发送。
     */
    @Bean
    @Primary
    public JavaMailSender javaMailSender() {
        return Mockito.mock(JavaMailSender.class);
    }

    /**
     * Mock EmailService：测试环境不发送真实邮件。
     */
    @Bean
    @Primary
    public EmailService emailService() {
        return Mockito.mock(EmailService.class);
    }

    /**
     * Mock SmsService：测试环境不发送真实短信。
     */
    @Bean
    @Primary
    public SmsService smsService() {
        return Mockito.mock(SmsService.class);
    }
}
