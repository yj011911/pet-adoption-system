package com.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Refresh Token 服务：使用 Redis 存储 refresh token，
 * 支持保存、查询、删除操作，实现 token 轮转机制。
 */
@Service
public class RefreshTokenService {

    private static final String REFRESH_PREFIX = "refresh:";

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    /**
     * 保存 refresh token 到 Redis（以用户名为 key）
     * 每个用户同时只保留一个有效的 refresh token
     */
    public void save(String username, String refreshToken) {
        String key = REFRESH_PREFIX + username;
        redisTemplate.opsForValue().set(key, refreshToken, refreshExpiration, TimeUnit.MILLISECONDS);
    }

    /**
     * 获取用户当前的 refresh token
     */
    public String get(String username) {
        String key = REFRESH_PREFIX + username;
        Object value = redisTemplate.opsForValue().get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * 删除用户的 refresh token（登出时调用）
     */
    public void delete(String username) {
        String key = REFRESH_PREFIX + username;
        redisTemplate.delete(key);
    }

    /**
     * 验证 refresh token 是否与 Redis 中存储的一致
     */
    public boolean isValid(String username, String refreshToken) {
        String stored = get(username);
        return refreshToken.equals(stored);
    }
}
