package com.example.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.security.JwtUtil;
import com.example.mapper.UserMapper;
import com.example.model.User;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UserController 单元测试（个人中心）
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("用户控制器测试 - UserController")
class UserControllerTest {

    @Mock private UserMapper userMapper;
    @Mock private JwtUtil jwtUtil;

    @InjectMocks
    private UserController userController;

    private MockMvc mockMvc;
    private User testUser;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), User.class);
        mockMvc = MockMvcBuilders.standaloneSetup(userController).build();

        // 注入 uploadPath（@Value 注解的字段）
        ReflectionTestUtils.setField(userController, "uploadPath", "D:/test-uploads/");

        testUser = new User();
        testUser.setId(1);
        testUser.setUsername("user1");
        testUser.setNickname("小明");
        testUser.setAvatar("/images/avatar.jpg");
        testUser.setPhone("13800138000");
        testUser.setEmail("user1@example.com");
        testUser.setBio("热爱小动物");
        testUser.setRole(0);
        testUser.setCreateTime(LocalDateTime.now());
    }

    // ======================== getProfile() ========================

    @Nested
    @DisplayName("getProfile() - 获取个人信息")
    class GetProfileTests {

        @Test
        @DisplayName("用户存在 → 返回完整个人信息")
        void userExists_returnsProfile() throws Exception {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);

            mockMvc.perform(get("/users/profile")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.username").value("user1"))
                    .andExpect(jsonPath("$.data.nickname").value("小明"))
                    .andExpect(jsonPath("$.data.phone").value("13800138000"))
                    .andExpect(jsonPath("$.data.email").value("user1@example.com"))
                    .andExpect(jsonPath("$.data.bio").value("热爱小动物"))
                    .andExpect(jsonPath("$.data.role").value(0));
        }

        @Test
        @DisplayName("用户不存在 → 返回错误")
        void userNotExists_returnsError() throws Exception {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            mockMvc.perform(get("/users/profile")
                            .requestAttr("username", "nobody"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("用户不存在"));
        }
    }

    // ======================== updateProfile() ========================

    @Nested
    @DisplayName("updateProfile() - 更新个人信息")
    class UpdateProfileTests {

        @Test
        @DisplayName("更新昵称和手机号 → 成功")
        void updateNicknameAndPhone_success() throws Exception {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            mockMvc.perform(put("/users/profile")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nickname\":\"大明\",\"phone\":\"13900139000\"}")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value("个人信息已更新"));

            verify(userMapper).updateById(testUser);
        }

        @Test
        @DisplayName("用户不存在 → 返回错误")
        void userNotExists_returnsError() throws Exception {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            mockMvc.perform(put("/users/profile")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nickname\":\"大明\"}")
                            .requestAttr("username", "nobody"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500));
        }
    }

    // ======================== saveAvatar() ========================

    @Nested
    @DisplayName("saveAvatar() - 保存头像路径")
    class SaveAvatarTests {

        @Test
        @DisplayName("合法路径 → 保存成功")
        void validPath_success() throws Exception {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            mockMvc.perform(put("/users/avatar")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"avatar\":\"/images/new-avatar.jpg\"}")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value("头像已更新"));
        }

        @Test
        @DisplayName("头像路径为空 → 返回错误")
        void emptyPath_returnsError() throws Exception {
            mockMvc.perform(put("/users/avatar")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"avatar\":\"\"}")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("头像路径不能为空"));

            verify(userMapper, never()).updateById(any(User.class));
        }

        @Test
        @DisplayName("用户不存在 → 返回错误")
        void userNotExists_returnsError() throws Exception {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            mockMvc.perform(put("/users/avatar")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"avatar\":\"/images/avatar.jpg\"}")
                            .requestAttr("username", "nobody"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("用户不存在"));
        }
    }
}
