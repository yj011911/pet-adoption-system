package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.security.JwtUtil;
import com.example.mapper.UserMapper;
import com.example.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * AuthServiceImpl 单元测试
 * 使用 Mockito 模拟 UserMapper 和 JwtUtil，不需要真实数据库
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("认证服务测试")
class AuthServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private AuthServiceImpl authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1);
        testUser.setUsername("testuser");
        // BCrypt 加密的 "Password1"
        testUser.setPassword("$2a$10$WUPINhslKHWRyUyOiJETIuMZf.zwhkfJanySp6TaBiGiq.iYAdZVW");
        testUser.setRole(0);
        testUser.setStatus(0);
    }

    // ==================== 登录测试 ====================

    @Nested
    @DisplayName("login() 登录测试")
    class LoginTests {

        @Test
        @DisplayName("正确用户名和密码 → 返回 JWT Token")
        void login_validCredentials_returnsToken() {
            // 模拟：根据用户名查到用户
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(jwtUtil.generateToken("testuser", 0)).thenReturn("mock-jwt-token");

            String token = authService.login("testuser", "Password1");

            assertEquals("mock-jwt-token", token);
            verify(jwtUtil).generateToken("testuser", 0);
        }

        @Test
        @DisplayName("用户不存在 → 抛出异常")
        void login_userNotFound_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.login("nobody", "Password1"));
        }

        @Test
        @DisplayName("密码错误 → 抛出异常")
        void login_wrongPassword_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.login("testuser", "WrongPassword1"));
        }

        @Test
        @DisplayName("账号被禁用 → 抛出异常")
        void login_disabledAccount_throwsException() {
            testUser.setStatus(1);
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);

            assertThrows(RuntimeException.class,
                    () -> authService.login("testuser", "Password1"));
        }
    }

    // ==================== 注册测试 ====================

    @Nested
    @DisplayName("register() 注册测试")
    class RegisterTests {

        @Test
        @DisplayName("合法数据 → 注册成功")
        void register_validData_success() {
            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(userMapper.insert(any(User.class))).thenReturn(1);

            assertDoesNotThrow(() -> authService.register("newuser", "Password1", "test@example.com", null));
            verify(userMapper).insert(any(User.class));
        }

        @Test
        @DisplayName("邮箱为空或格式错误 → 抛出异常")
        void register_invalidEmail_throwsException() {
            assertThrows(IllegalArgumentException.class,
                    () -> authService.register("newuser", "Password1", null, null));
            assertThrows(IllegalArgumentException.class,
                    () -> authService.register("newuser", "Password1", "bademail", null));
        }

        @Test
        @DisplayName("用户名为空 → 抛出异常")
        void register_emptyUsername_throwsException() {
            assertThrows(IllegalArgumentException.class,
                    () -> authService.register("", "Password1", "test@example.com", null));
        }

        @Test
        @DisplayName("用户名为 null → 抛出异常")
        void register_nullUsername_throwsException() {
            assertThrows(IllegalArgumentException.class,
                    () -> authService.register(null, "Password1", "test@example.com", null));
        }

        @Test
        @DisplayName("用户名超过20位 → 抛出异常")
        void register_longUsername_throwsException() {
            assertThrows(IllegalArgumentException.class,
                    () -> authService.register("a".repeat(21), "Password1", "test@example.com", null));
        }

        @Test
        @DisplayName("用户名已存在 → 抛出异常")
        void register_duplicateUsername_throwsException() {
            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L).thenReturn(0L);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.register("existing", "Password1", "test@example.com", null));
        }

        @Test
        @DisplayName("邮箱已被注册 → 抛出异常")
        void register_duplicateEmail_throwsException() {
            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L).thenReturn(1L);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.register("newuser", "Password1", "dup@example.com", null));
        }

        @Test
        @DisplayName("密码不符合复杂度要求 → 抛出异常")
        void register_weakPassword_throwsException() {
            assertThrows(IllegalArgumentException.class,
                    () -> authService.register("newuser", "123", "test@example.com", null));
        }
    }

    // ==================== 修改密码测试 ====================

    @Nested
    @DisplayName("changePassword() 修改密码测试")
    class ChangePasswordTests {

        @Test
        @DisplayName("正确旧密码 + 合法新密码 → 修改成功")
        void changePassword_validData_success() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            assertDoesNotThrow(() ->
                    authService.changePassword("testuser", "Password1", "NewPass123"));
            verify(userMapper).updateById(any(User.class));
        }

        @Test
        @DisplayName("新密码不符合复杂度 → 抛出异常")
        void changePassword_weakNewPassword_throwsException() {
            assertThrows(IllegalArgumentException.class,
                    () -> authService.changePassword("testuser", "Password1", "abc"));
        }

        @Test
        @DisplayName("用户不存在 → 抛出异常")
        void changePassword_userNotFound_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.changePassword("nobody", "Password1", "NewPass123"));
        }

        @Test
        @DisplayName("旧密码错误 → 抛出异常")
        void changePassword_wrongOldPassword_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.changePassword("testuser", "WrongOld1", "NewPass123"));
        }

        @Test
        @DisplayName("新旧密码相同 → 抛出异常")
        void changePassword_samePassword_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.changePassword("testuser", "Password1", "Password1"));
        }
    }

    // ==================== 管理员重置密码测试 ====================

    @Nested
    @DisplayName("adminResetPassword() 管理员重置密码测试")
    class AdminResetTests {

        @Test
        @DisplayName("用户存在 → 重置为 123456")
        void adminReset_userExists_success() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            assertDoesNotThrow(() -> authService.adminResetPassword("testuser"));
            verify(userMapper).updateById((User) argThat((User user) ->
                    user.getPassword() != null && !user.getPassword().isEmpty()
            ));
        }

        @Test
        @DisplayName("用户不存在 → 抛出异常")
        void adminReset_userNotFound_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            assertThrows(IllegalArgumentException.class,
                    () -> authService.adminResetPassword("nobody"));
        }
    }
}
