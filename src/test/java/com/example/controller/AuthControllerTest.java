package com.example.controller;

import com.example.service.JwtBlacklistService;
import com.example.security.JwtUtil;
import com.example.service.AuthService;
import com.example.service.LoginRateLimiter;
import com.example.service.OperationLogService;
import com.example.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.MessageDigest;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("认证控制器集成测试")
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private OperationLogService operationLogService;

    @Mock
    private LoginRateLimiter loginRateLimiter;

    @Mock
    private JwtBlacklistService jwtBlacklistService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
    }

    /**
     * 模拟前端 SHA-256 哈希（与 api/index.js 中的 sha256 函数行为一致）
     */
    private static String sha256(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] hash = md.digest(input.getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    // ======================== 登录接口测试 ========================

    @Test
    @DisplayName("登录成功 - 返回双 Token（access + refresh）")
    void loginSuccess() throws Exception {
        String hashedPassword = sha256("password123");
        String loginJson = "{\"username\":\"testuser\",\"password\":\"" + hashedPassword + "\"}";

        when(loginRateLimiter.getRemainingLockSeconds(anyString())).thenReturn(0);
        when(authService.login("testuser", hashedPassword)).thenReturn("jwt-token-abc123");
        when(jwtUtil.extractRole("jwt-token-abc123")).thenReturn(0);
        when(jwtUtil.generateRefreshToken("testuser", 0)).thenReturn("refresh-token-xyz789");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.accessToken").value("jwt-token-abc123"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-token-xyz789"))
                .andExpect(jsonPath("$.message").value("操作成功"));

        // 验证登录成功后清除了失败记录并记录了操作日志
        verify(loginRateLimiter).clearRecord(anyString());
        verify(refreshTokenService).save("testuser", "refresh-token-xyz789");
        verify(operationLogService).log("testuser", "LOGIN", "用户 testuser 登录成功");
    }

    @Test
    @DisplayName("登录失败 - 用户名或密码错误")
    void loginInvalidCredentials() throws Exception {
        String hashedPassword = sha256("wrongpass");
        String loginJson = "{\"username\":\"baduser\",\"password\":\"" + hashedPassword + "\"}";

        when(loginRateLimiter.getRemainingLockSeconds(anyString())).thenReturn(0);
        when(authService.login("baduser", hashedPassword))
                .thenThrow(new IllegalArgumentException("用户名或密码错误"));
        when(loginRateLimiter.recordFailure(anyString())).thenReturn(4);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("用户名或密码错误（还剩 4 次尝试机会）"));

        // 验证失败后记录了失败次数
        verify(loginRateLimiter).recordFailure(anyString());
        verify(operationLogService, never()).log(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("登录失败 - 频率限制触发（连续失败过多被锁定）")
    void loginRateLimited() throws Exception {
        String loginJson = "{\"username\":\"lockeduser\",\"password\":\"" + sha256("any") + "\"}";

        // 模拟已被锁定，剩余 120 秒
        when(loginRateLimiter.getRemainingLockSeconds(anyString())).thenReturn(120);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("登录尝试过于频繁，请 120 秒后再试"));

        // 被锁定时不应调用 authService.login
        verify(authService, never()).login(anyString(), anyString());
    }

    // ======================== 注册接口测试 ========================

    @Test
    @DisplayName("注册成功")
    void registerSuccess() throws Exception {
        String hashedPassword = sha256("Pass1234");
        String registerJson = "{\"username\":\"newuser\",\"password\":\"" + hashedPassword + "\",\"email\":\"new@example.com\"}";

        doNothing().when(authService).register(eq("newuser"), eq(hashedPassword), eq("new@example.com"), isNull());

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value("注册成功"))
                .andExpect(jsonPath("$.message").value("操作成功"));

        verify(authService).register(eq("newuser"), eq(hashedPassword), eq("new@example.com"), isNull());
    }

    @Test
    @DisplayName("注册失败 - 用户名已存在")
    void registerDuplicateUsername() throws Exception {
        String hashedPassword = sha256("Pass1234");
        String registerJson = "{\"username\":\"existinguser\",\"password\":\"" + hashedPassword + "\",\"email\":\"dup@example.com\"}";

        doThrow(new IllegalArgumentException("用户名已存在"))
                .when(authService).register(eq("existinguser"), eq(hashedPassword), eq("dup@example.com"), isNull());

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("用户名已存在"));
    }

    // ======================== 修改密码接口测试 ========================

    @Test
    @DisplayName("修改密码成功")
    void changePasswordSuccess() throws Exception {
        String hashedOld = sha256("oldPass123");
        String hashedNew = sha256("NewPass456");
        String changeJson = "{\"oldPassword\":\"" + hashedOld + "\",\"newPassword\":\"" + hashedNew + "\"}";

        doNothing().when(authService).changePassword("admin", hashedOld, hashedNew);

        mockMvc.perform(put("/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeJson)
                        .requestAttr("username", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value("密码修改成功"))
                .andExpect(jsonPath("$.message").value("操作成功"));

        verify(authService).changePassword("admin", hashedOld, hashedNew);
    }
}
