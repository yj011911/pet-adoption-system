package com.example.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.UserMapper;
import com.example.service.OperationLogService;
import com.example.service.UserService;
import com.example.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UsersController 单元测试（管理员用户管理）
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("管理员用户管理控制器测试 - UsersController")
class UsersControllerTest {

    @Mock private UserService userService;
    @Mock private OperationLogService operationLogService;
    @Mock private UserMapper userMapper;

    @InjectMocks
    private UsersController usersController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(usersController).build();
    }

    // ======================== listUsers() ========================

    @Nested
    @DisplayName("listUsers() - 分页用户列表")
    class ListUsersTests {

        @Test
        @DisplayName("正常分页 → 返回用户列表")
        void normalPage_returnsUsers() throws Exception {
            Page<User> page = new Page<>(1, 10);
            page.setRecords(new ArrayList<>());
            page.setTotal(0);

            when(userService.getAllUsers(1, 10)).thenReturn(page);

            mockMvc.perform(get("/users/admin/list?pageNum=1&pageSize=10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    // ======================== setUserStatus() ========================

    @Nested
    @DisplayName("setUserStatus() - 设置用户状态")
    class SetUserStatusTests {

        @Test
        @DisplayName("禁用普通用户 → 成功并记录日志")
        void disableUser_success() throws Exception {
            doNothing().when(userService).setUserStatus("user1", 1);
            doNothing().when(operationLogService).log(anyString(), anyString(), anyString());

            mockMvc.perform(put("/users/admin/user1/status")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":1}")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(userService).setUserStatus("user1", 1);
            verify(operationLogService).log(eq("admin"), contains("禁用"), anyString());
        }

        @Test
        @DisplayName("启用用户 → 成功并记录日志")
        void enableUser_success() throws Exception {
            doNothing().when(userService).setUserStatus("user1", 0);
            doNothing().when(operationLogService).log(anyString(), anyString(), anyString());

            mockMvc.perform(put("/users/admin/user1/status")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":0}")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(operationLogService).log(eq("admin"), contains("启用"), anyString());
        }

        @Test
        @DisplayName("status 参数无效 → 返回错误")
        void invalidStatus_returnsError() throws Exception {
            mockMvc.perform(put("/users/admin/user1/status")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":99}")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("status 参数无效，必须为 0 或 1"));

            verify(userService, never()).setUserStatus(anyString(), any());
        }
    }

    // ======================== deleteUser() ========================

    @Nested
    @DisplayName("deleteUser() - 删除用户")
    class DeleteUserTests {

        @Test
        @DisplayName("删除其他用户 → 成功并记录日志")
        void deleteOtherUser_success() throws Exception {
            doNothing().when(userService).deleteUser("user1");
            doNothing().when(operationLogService).log(anyString(), anyString(), anyString());

            mockMvc.perform(delete("/users/admin/user1")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(userService).deleteUser("user1");
        }

        @Test
        @DisplayName("删除自己 → 返回错误")
        void deleteSelf_returnsError() throws Exception {
            mockMvc.perform(delete("/users/admin/admin")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("不能删除自己的账号"));

            verify(userService, never()).deleteUser(anyString());
        }
    }

    // ======================== getUserAdoptions() ========================

    @Nested
    @DisplayName("getUserAdoptions() - 用户领养记录")
    class GetUserAdoptionsTests {

        @Test
        @DisplayName("有领养记录 → 返回列表")
        void hasAdoptions_returnsList() throws Exception {
            when(userService.getUserAdoptions("user1"))
                    .thenReturn(List.of(Map.of("petName", "旺财", "status", 0)));

            mockMvc.perform(get("/users/admin/user1/adoptions"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data[0].petName").value("旺财"));
        }
    }

    // ======================== getUserStats() ========================

    @Nested
    @DisplayName("getUserStats() - 用户统计")
    class GetUserStatsTests {

        @Test
        @DisplayName("正常统计 → 返回三类用户数量")
        void normalStats_returnsCounts() throws Exception {
            when(userService.countUsers()).thenReturn(100L);
            when(userMapper.selectCount(any(LambdaQueryWrapper.class)))
                    .thenReturn(85L, 15L); // 活跃 85，禁用 15

            mockMvc.perform(get("/users/admin/stats"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.totalUsers").value(100))
                    .andExpect(jsonPath("$.data.activeUsers").value(85))
                    .andExpect(jsonPath("$.data.disabledUsers").value(15));
        }

        @Test
        @DisplayName("无用户数据 → 各统计为 0")
        void noUsers_returnsZeros() throws Exception {
            when(userService.countUsers()).thenReturn(0L);
            when(userMapper.selectCount(any(LambdaQueryWrapper.class)))
                    .thenReturn(0L, 0L);

            mockMvc.perform(get("/users/admin/stats"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalUsers").value(0))
                    .andExpect(jsonPath("$.data.activeUsers").value(0))
                    .andExpect(jsonPath("$.data.disabledUsers").value(0));
        }
    }
}
