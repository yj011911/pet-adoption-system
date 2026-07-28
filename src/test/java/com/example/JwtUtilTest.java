package com.example;

import com.example.security.JwtUtil;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtUtil 单元测试 — 纯 Java，不需要 Spring 容器
 */
@DisplayName("JWT 工具类测试")
class JwtUtilTest {

    private JwtUtil jwtUtil;
    private JwtUtil expiredJwtUtil;

    @BeforeEach
    void setUp() {
        // 正常过期时间：1 小时，refresh token 过期时间：7 天
        jwtUtil = new JwtUtil("test-secret-key-for-unit-test-2026", 3600000L, 604800000L);
        // 已过期：-1ms（签发的瞬间就过期了）
        expiredJwtUtil = new JwtUtil("test-secret-key-for-unit-test-2026", -1L, -1L);
    }

    // ======================== generateToken() ========================

    @Nested
    @DisplayName("generateToken() - 生成 Token")
    class GenerateTokenTests {

        @Test
        @DisplayName("普通用户 token 包含正确的 username 和 role")
        void generateToken_normalUser_containsCorrectClaims() {
            String token = jwtUtil.generateToken("user1", 0);

            assertNotNull(token);
            assertFalse(token.isEmpty());

            String username = jwtUtil.extractUsername(token);
            Integer role = jwtUtil.extractRole(token);

            assertEquals("user1", username);
            assertEquals(0, role);
        }

        @Test
        @DisplayName("管理员 token 包含正确的 username 和 role")
        void generateToken_admin_containsCorrectClaims() {
            String token = jwtUtil.generateToken("admin", 1);

            assertEquals("admin", jwtUtil.extractUsername(token));
            assertEquals(1, jwtUtil.extractRole(token));
        }

        @Test
        @DisplayName("每次生成的 token 都不同（因为 iat 时间不同）")
        void generateToken_multipleCalls_differentTokens() throws Exception {
            String token1 = jwtUtil.generateToken("user1", 0);
            // JWT iat 使用秒级精度，需等待至少 1 秒确保时间戳变化
            Thread.sleep(1100);
            String token2 = jwtUtil.generateToken("user1", 0);

            assertNotEquals(token1, token2);
        }
    }

    // ======================== extractUsername() ========================

    @Nested
    @DisplayName("extractUsername() - 解析用户名")
    class ExtractUsernameTests {

        @Test
        @DisplayName("有效 token → 返回正确的用户名")
        void extractUsername_validToken_returnsUsername() {
            String token = jwtUtil.generateToken("alice", 0);

            String username = jwtUtil.extractUsername(token);

            assertEquals("alice", username);
        }

        @Test
        @DisplayName("不同密钥签发的 token → 解析失败")
        void extractUsername_wrongKeyToken_throwsException() {
            SecretKey wrongKey = Keys.hmacShaKeyFor("wrong-secret-key-for-testing-2026".getBytes());
            String wrongToken = Jwts.builder()
                    .claims(Map.of("username", "hacker", "role", 0))
                    .issuedAt(new Date())
                    .expiration(new Date(System.currentTimeMillis() + 3600000))
                    .signWith(wrongKey)
                    .compact();

            assertThrows(Exception.class, () -> jwtUtil.extractUsername(wrongToken));
        }

        @Test
        @DisplayName("过期 token → 抛出 ExpiredJwtException")
        void extractUsername_expiredToken_throwsException() {
            String expiredToken = expiredJwtUtil.generateToken("user1", 0);

            // 短暂等待确保过期
            try { Thread.sleep(1); } catch (InterruptedException ignored) {}

            assertThrows(ExpiredJwtException.class, () -> expiredJwtUtil.extractUsername(expiredToken));
        }

        @Test
        @DisplayName("被篡改的 token → 解析失败")
        void extractUsername_tamperedToken_throwsException() {
            String token = jwtUtil.generateToken("alice", 0);
            // 篡改 token（修改末尾字符）
            String tamperedToken = token.substring(0, token.length() - 2) + "XX";

            assertThrows(Exception.class, () -> jwtUtil.extractUsername(tamperedToken));
        }
    }

    // ======================== extractRole() ========================

    @Nested
    @DisplayName("extractRole() - 解析角色")
    class ExtractRoleTests {

        @Test
        @DisplayName("用户 role=0 → 返回 0")
        void extractRole_normalUser_returnsZero() {
            String token = jwtUtil.generateToken("user1", 0);

            assertEquals(0, jwtUtil.extractRole(token));
        }

        @Test
        @DisplayName("管理员 role=1 → 返回 1")
        void extractRole_admin_returnsOne() {
            String token = jwtUtil.generateToken("admin", 1);

            assertEquals(1, jwtUtil.extractRole(token));
        }
    }

    // ======================== getRemainingExpiration() ========================

    @Nested
    @DisplayName("getRemainingExpiration() - 获取剩余过期时间")
    class GetRemainingExpirationTests {

        @Test
        @DisplayName("新生成的 token → 剩余时间接近 1 小时")
        void freshToken_returnsAboutOneHour() {
            String token = jwtUtil.generateToken("user1", 0);

            long remaining = jwtUtil.getRemainingExpiration(token);

            // 剩余时间应在 0 到 3600000ms（1小时）之间
            assertTrue(remaining > 0, "剩余时间应 > 0，实际为 " + remaining);
            assertTrue(remaining <= 3600000, "剩余时间应 <= 1 小时，实际为 " + remaining);
        }

        @Test
        @DisplayName("已过期 token → 返回负数")
        void expiredToken_returnsNegative() {
            String expiredToken = expiredJwtUtil.generateToken("user1", 0);
            try { Thread.sleep(1); } catch (InterruptedException ignored) {}

            long remaining = jwtUtil.getRemainingExpiration(expiredToken);

            assertTrue(remaining < 0, "过期 token 剩余时间应为负数，实际为 " + remaining);
        }
    }
}
