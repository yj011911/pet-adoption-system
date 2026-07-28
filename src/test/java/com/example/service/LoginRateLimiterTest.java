package com.example.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * LoginRateLimiter 单元测试 — Redis 版本
 * 使用 Mockito 模拟 RedisTemplate，不需要真实 Redis 连接
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("登录速率限制器测试（Redis）")
class LoginRateLimiterTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private LoginRateLimiter limiter;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    // ======================== getRemainingLockSeconds() ========================

    @Nested
    @DisplayName("getRemainingLockSeconds() - 查询锁定状态")
    class GetRemainingLockSecondsTests {

        @Test
        @DisplayName("无失败记录 → 返回 0（未锁定）")
        void noRecord_returnsZero() {
            when(valueOperations.get("rate:user1")).thenReturn(null);

            assertEquals(0, limiter.getRemainingLockSeconds("user1"));
        }

        @Test
        @DisplayName("失败次数 < 5 → 返回 0（未触发锁定）")
        void fewFailures_returnsZero() {
            when(valueOperations.get("rate:user1")).thenReturn(3);

            assertEquals(0, limiter.getRemainingLockSeconds("user1"));
        }

        @Test
        @DisplayName("失败 5 次 → 返回正数（已锁定）")
        void maxFailures_returnsPositive() {
            when(valueOperations.get("rate:locked-user")).thenReturn(5);
            when(redisTemplate.getExpire("rate:locked-user", TimeUnit.SECONDS)).thenReturn(180L);

            int remaining = limiter.getRemainingLockSeconds("locked-user");
            assertTrue(remaining > 0, "锁定后剩余秒数应 > 0");
        }
    }

    // ======================== recordFailure() ========================

    @Nested
    @DisplayName("recordFailure() - 记录失败")
    class RecordFailureTests {

        @Test
        @DisplayName("首次失败 → 剩余 4 次尝试机会")
        void firstFailure_returnsFour() {
            when(valueOperations.increment("rate:new-user", 1L)).thenReturn(1L);
            when(redisTemplate.expire(eq("rate:new-user"), eq(300L), eq(TimeUnit.SECONDS)))
                    .thenReturn(true);

            assertEquals(4, limiter.recordFailure("new-user"));
        }

        @Test
        @DisplayName("第 5 次失败 → 剩余 0 次")
        void fifthFailure_returnsZero() {
            when(valueOperations.increment("rate:user1", 1L)).thenReturn(5L);
            when(redisTemplate.expire(eq("rate:user1"), eq(300L), eq(TimeUnit.SECONDS)))
                    .thenReturn(true);

            assertEquals(0, limiter.recordFailure("user1"));
        }

        @Test
        @DisplayName("超过 5 次 → 返回 0 而非负数")
        void beyondMax_returnsZero() {
            when(valueOperations.increment("rate:user1", 1L)).thenReturn(6L);
            when(redisTemplate.expire(eq("rate:user1"), eq(300L), eq(TimeUnit.SECONDS)))
                    .thenReturn(true);

            assertEquals(0, limiter.recordFailure("user1"));
        }
    }

    // ======================== clearRecord() ========================

    @Nested
    @DisplayName("clearRecord() - 清除失败记录")
    class ClearRecordTests {

        @Test
        @DisplayName("清除后 → getRemainingLockSeconds 返回 0")
        void afterClear_returnsZero() {
            when(redisTemplate.delete("rate:user1")).thenReturn(true);
            when(valueOperations.get("rate:user1")).thenReturn(null);

            limiter.clearRecord("user1");

            assertEquals(0, limiter.getRemainingLockSeconds("user1"));
        }
    }
}
