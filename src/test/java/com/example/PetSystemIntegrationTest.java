package com.example;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 集成测试：使用 H2 内存数据库，启动完整的 Spring 上下文
 * 验证端到端流程：注册 → 登录 → 访问受保护接口 → 权限校验
 * Redis 相关 Bean 通过 TestRedisConfig 提供 mock 实现
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestRedisConfig.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("端到端集成测试")
class PetSystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String userToken;
    private static String user2Token;

    // ==================== 1. 公开接口测试 ====================

    @Test
    @Order(1)
    @DisplayName("Hello 接口 - 无需认证即可访问")
    void helloEndpoint_publicAccess() throws Exception {
        mockMvc.perform(get("/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("Hello! Spring Boot is running!"));
    }

    @Test
    @Order(2)
    @DisplayName("已发布公告 - 无需认证即可访问")
    void publishedAnnouncements_publicAccess() throws Exception {
        mockMvc.perform(get("/announcements/published"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    // ==================== 2. 注册测试 ====================

    @Test
    @Order(10)
    @DisplayName("注册用户 testuser → 成功")
    void registerUser1_success() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"Pass1234\",\"email\":\"test@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value("注册成功"));
    }

    @Test
    @Order(11)
    @DisplayName("注册用户 testuser2 → 成功")
    void registerUser2_success() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser2\",\"password\":\"User2Pass1\",\"email\":\"test2@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(12)
    @DisplayName("注册重复用户名 → 失败")
    void registerDuplicate_returnsError() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"Pass1234\",\"email\":\"test@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("用户名已存在"));
    }

    @Test
    @Order(13)
    @DisplayName("注册弱密码 → 失败")
    void registerWeakPassword_returnsError() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"weakuser\",\"password\":\"123\",\"email\":\"weak@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    // ==================== 3. 登录测试 ====================

    @Test
    @Order(20)
    @DisplayName("testuser 登录 → 获取 JWT Token")
    void loginUser1_returnsToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"Pass1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        userToken = node.get("data").get("accessToken").asText();
        Assertions.assertNotNull(userToken, "用户 Token 不应为空");
        Assertions.assertFalse(userToken.isEmpty());
    }

    @Test
    @Order(21)
    @DisplayName("testuser2 登录 → 获取第二个 Token")
    void loginUser2_returnsToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser2\",\"password\":\"User2Pass1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        user2Token = node.get("data").get("accessToken").asText();
        Assertions.assertNotNull(user2Token, "用户 Token 不应为空");
    }

    @Test
    @Order(22)
    @DisplayName("错误密码登录 → 失败")
    void loginWrongPassword_returnsError() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"WrongPass1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("密码错误（还剩 4 次尝试机会）"));
    }

    // ==================== 4. 认证后访问受保护接口 ====================

    @Test
    @Order(30)
    @DisplayName("携带 Token → 访问个人信息成功")
    void withToken_accessProfile_success() throws Exception {
        mockMvc.perform(get("/users/profile")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("testuser"));
    }

    @Test
    @Order(31)
    @DisplayName("无 Token → 访问受保护接口被拦截")
    void withoutToken_accessProtected_unauthorized() throws Exception {
        mockMvc.perform(get("/users/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(32)
    @DisplayName("普通用户 → 访问管理员接口被拒绝（@PreAuthorize 生效）")
    void normalUser_accessAdmin_denied() throws Exception {
        mockMvc.perform(get("/users/admin/list")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(33)
    @DisplayName("用户只能查看自己的个人信息（不能越权）")
    void userCannotAccessOthersProfile_viaDifferentToken() throws Exception {
        // user2Token 对应 testuser2，访问个人信息应返回 testuser2 的数据
        mockMvc.perform(get("/users/profile")
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("testuser2"));
    }

    // ==================== 5. 修改密码测试 ====================

    @Test
    @Order(40)
    @DisplayName("修改密码 → 成功")
    void changePassword_validData_success() throws Exception {
        mockMvc.perform(put("/auth/change-password")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"Pass1234\",\"newPassword\":\"NewPass567\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(41)
    @DisplayName("用旧密码登录 → 失败（密码已改）")
    void loginWithOldPassword_fails() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"Pass1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    @Test
    @Order(42)
    @DisplayName("用新密码登录 → 成功")
    void loginWithNewPassword_success() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testuser\",\"password\":\"NewPass567\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
