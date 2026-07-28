package com.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 登录速率限制器 — Redis 实现。
 * 基于 IP+用户名统计失败次数，超过阈值后自动锁定 5 分钟。
 * 相比内存版本，应用重启后计数不丢失。
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;                // 最大失败次数
    private static final long LOCK_DURATION_SEC = 5 * 60;     // 锁定 5 分钟
    private static final String KEY_PREFIX = "rate:";

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 检查指定 key 是否处于锁定状态
     * @param key IP 或 IP:用户名
     * @return 剩余锁定秒数，0 表示未锁定
     */
    public int getRemainingLockSeconds(String key) {
        String redisKey = KEY_PREFIX + key;
        Object val = redisTemplate.opsForValue().get(redisKey);
        if (val == null) return 0;

        int attempts = toInt(val);
        if (attempts >= MAX_ATTEMPTS) {
            Long ttl = redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
            return ttl != null && ttl > 0 ? ttl.intValue() : 0;
        }
        return 0;
    }

    /**
     * 记录一次登录失败
     * @param key IP 或 IP:用户名
     * @return 剩余尝试次数
     */
    public int recordFailure(String key) {
        String redisKey = KEY_PREFIX + key;
        Long newCount = redisTemplate.opsForValue().increment(redisKey, 1);
        // 每次失败重置 5 分钟 TTL
        redisTemplate.expire(redisKey, LOCK_DURATION_SEC, TimeUnit.SECONDS);

        int count = newCount != null ? newCount.intValue() : 1;
        return Math.max(0, MAX_ATTEMPTS - count);
    }

    /**
     * 登录成功后清除失败记录
     * @param key IP 或 IP:用户名
     */
    public void clearRecord(String key) {
        String redisKey = KEY_PREFIX + key;
        redisTemplate.delete(redisKey);
    }

    private int toInt(Object val) {
        if (val instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(val.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
