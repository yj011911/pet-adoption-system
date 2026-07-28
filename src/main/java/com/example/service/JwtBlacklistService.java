package com.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * JWT 黑名单服务：用户登出时将 token 加入 Redis 黑名单，
 * 后续请求检查黑名单拦截已登出的 token。
 * 同时提供“密码已修改”的用户级失效标记：改密码后，
 * 此前签发的所有 token 全部作废，实现其他设备强制下线。
 */
@Service
public class JwtBlacklistService {

    private static final String BLACKLIST_PREFIX = "blacklist:";
    private static final String PWD_CHANGED_PREFIX = "pwd_changed:";

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 将 token 加入黑名单
     * @param token JWT token
     * @param expirationMs 剩余有效时间（毫秒），token 过期后无需再保留在黑名单中
     */
    public void addToBlacklist(String token, long expirationMs) {
        if (expirationMs <= 0) return;
        String key = BLACKLIST_PREFIX + token;
        redisTemplate.opsForValue().set(key, "1", expirationMs, TimeUnit.MILLISECONDS);
    }

    /**
     * 检查 token 是否在黑名单中
     * @return true 表示已被拉黑，应当拒绝
     */
    public boolean isBlacklisted(String token) {
        String key = BLACKLIST_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 标记用户密码已修改：记录修改时刻，此前签发的 token 全部失效
     * @param ttlMs 标记保留时长（取 refresh token 有效期，覆盖所有存活 token）
     */
    public void markPasswordChanged(String username, long ttlMs) {
        if (ttlMs <= 0) return;
        String key = PWD_CHANGED_PREFIX + username;
        redisTemplate.opsForValue().set(key, System.currentTimeMillis(), ttlMs, TimeUnit.MILLISECONDS);
    }

    /**
     * 检查 token 是否在密码修改之前签发
     * @param issuedAtMs token 的签发时间（毫秒）
     * @return true 表示密码已修改且该 token 是旧 token，应当拒绝
     */
    public boolean isIssuedBeforePasswordChange(String username, long issuedAtMs) {
        Object changedAt = redisTemplate.opsForValue().get(PWD_CHANGED_PREFIX + username);
        if (changedAt == null) return false;
        return issuedAtMs < Long.parseLong(changedAt.toString());
    }

    /**
     * 获取黑名单中的 token 数量（用于监控）
     */
    public long getBlacklistSize() {
        return redisTemplate.keys(BLACKLIST_PREFIX + "*") != null
                ? redisTemplate.keys(BLACKLIST_PREFIX + "*").size()
                : 0;
    }
}
