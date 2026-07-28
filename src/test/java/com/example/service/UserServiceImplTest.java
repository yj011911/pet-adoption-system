package com.example.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.AdoptionMapper;
import com.example.mapper.FavoriteMapper;
import com.example.mapper.PetCommentMapper;
import com.example.mapper.PetMapper;
import com.example.mapper.UserMapper;
import com.example.model.Adoption;
import com.example.model.Favorite;
import com.example.model.Pet;
import com.example.model.PetComment;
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

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UserServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("用户服务测试 - UserServiceImpl")
class UserServiceImplTest {

    @Mock private UserMapper userMapper;
    @Mock private AdoptionMapper adoptionMapper;
    @Mock private FavoriteMapper favoriteMapper;
    @Mock private PetCommentMapper petCommentMapper;
    @Mock private PetMapper petMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private User normalUser;
    private User adminUser;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), User.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Adoption.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Pet.class);

        normalUser = new User();
        normalUser.setId(2);
        normalUser.setUsername("normaluser");
        normalUser.setPassword("encoded-pass");
        normalUser.setRole(0);
        normalUser.setStatus(0);
        normalUser.setCreateTime(LocalDateTime.now());

        adminUser = new User();
        adminUser.setId(1);
        adminUser.setUsername("admin");
        adminUser.setRole(1);
        adminUser.setStatus(0);
    }

    // ======================== getAllUsers() ========================

    @Nested
    @DisplayName("getAllUsers() - 分页用户列表")
    class GetAllUsersTests {

        @Test
        @DisplayName("正常分页 → 返回密码已脱敏的用户列表")
        void normalPage_returnsDesensitizedUsers() {
            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                    .thenAnswer(inv -> {
                        Page<User> page = inv.getArgument(0);
                        page.setRecords(List.of(normalUser, adminUser));
                        page.setTotal(2);
                        return page;
                    });

            Page<User> result = userService.getAllUsers(1, 10);

            assertEquals(2, result.getTotal());
            // 密码应该已被脱敏
            for (User user : result.getRecords()) {
                assertNull(user.getPassword(), "返回给前端的数据中密码应为 null");
            }
        }
    }

    // ======================== setUserStatus() ========================

    @Nested
    @DisplayName("setUserStatus() - 设置用户状态")
    class SetUserStatusTests {

        @Test
        @DisplayName("正常用户 → 禁用成功")
        void disableNormalUser_success() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(normalUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            assertDoesNotThrow(() -> userService.setUserStatus("normaluser", 1));
            verify(userMapper).updateById(normalUser);
            assertEquals(1, normalUser.getStatus());
        }

        @Test
        @DisplayName("启用已禁用用户 → 成功")
        void enableDisabledUser_success() {
            normalUser.setStatus(1);
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(normalUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            assertDoesNotThrow(() -> userService.setUserStatus("normaluser", 0));
            assertEquals(0, normalUser.getStatus());
        }

        @Test
        @DisplayName("用户不存在 → 抛出异常")
        void userNotFound_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            assertThrows(IllegalArgumentException.class,
                    () -> userService.setUserStatus("nobody", 1));
        }

        @Test
        @DisplayName("尝试禁用管理员 → 抛出异常")
        void disablingAdmin_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(adminUser);

            assertThrows(IllegalArgumentException.class,
                    () -> userService.setUserStatus("admin", 1));
            verify(userMapper, never()).updateById(any(User.class));
        }
    }

    // ======================== deleteUser() ========================

    @Nested
    @DisplayName("deleteUser() - 删除用户")
    class DeleteUserTests {

        @Test
        @DisplayName("正常用户 → 级联删除收藏和评论后删除用户")
        void deleteNormalUser_cascadesData() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(normalUser);
            when(favoriteMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(3);
            when(petCommentMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(5);
            when(userMapper.deleteById(2)).thenReturn(1);

            assertDoesNotThrow(() -> userService.deleteUser("normaluser"));

            verify(favoriteMapper).delete(any(LambdaQueryWrapper.class));
            verify(petCommentMapper).delete(any(LambdaQueryWrapper.class));
            verify(userMapper).deleteById(2);
        }

        @Test
        @DisplayName("用户不存在 → 抛出异常")
        void userNotFound_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            assertThrows(IllegalArgumentException.class,
                    () -> userService.deleteUser("nobody"));
        }

        @Test
        @DisplayName("尝试删除管理员 → 抛出异常")
        void deletingAdmin_throwsException() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(adminUser);

            assertThrows(IllegalArgumentException.class,
                    () -> userService.deleteUser("admin"));
            verify(userMapper, never()).deleteById(any(Integer.class));
        }
    }

    // ======================== getUserAdoptions() ========================

    @Nested
    @DisplayName("getUserAdoptions() - 获取用户领养记录")
    class GetUserAdoptionsTests {

        @Test
        @DisplayName("有领养记录 → 返回含宠物名称的列表")
        void hasAdoptions_returnsWithPetNames() {
            Adoption adoption = new Adoption();
            adoption.setId(1);
            adoption.setPetId(10);
            adoption.setApplicantUsername("normaluser");
            adoption.setStatus(0);
            adoption.setCreateTime(LocalDateTime.now());

            Pet pet = new Pet();
            pet.setId(10);
            pet.setName("旺财");

            when(adoptionMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(adoption));
            when(petMapper.selectById(10)).thenReturn(pet);

            List<Map<String, Object>> result = userService.getUserAdoptions("normaluser");

            assertEquals(1, result.size());
            assertEquals("旺财", result.get(0).get("petName"));
            assertEquals(0, result.get(0).get("status"));
        }

        @Test
        @DisplayName("宠物已被删除 → petName 显示为'未知宠物'")
        void petDeleted_showsUnknownPet() {
            Adoption adoption = new Adoption();
            adoption.setId(1);
            adoption.setPetId(999);
            adoption.setApplicantUsername("normaluser");

            when(adoptionMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(adoption));
            when(petMapper.selectById(999)).thenReturn(null);

            List<Map<String, Object>> result = userService.getUserAdoptions("normaluser");

            assertEquals("未知宠物", result.get(0).get("petName"));
        }

        @Test
        @DisplayName("无领养记录 → 返回空列表")
        void noAdoptions_returnsEmptyList() {
            when(adoptionMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(Collections.emptyList());

            List<Map<String, Object>> result = userService.getUserAdoptions("normaluser");

            assertTrue(result.isEmpty());
        }
    }

    // ======================== countUsers() ========================

    @Nested
    @DisplayName("countUsers() - 统计用户数量")
    class CountUsersTests {

        @Test
        @DisplayName("有用户 → 返回正确的用户数")
        void hasUsers_returnsCount() {
            when(userMapper.selectCount(null)).thenReturn(42L);

            assertEquals(42L, userService.countUsers());
        }

        @Test
        @DisplayName("无用户 → 返回 0")
        void noUsers_returnsZero() {
            when(userMapper.selectCount(null)).thenReturn(0L);

            assertEquals(0L, userService.countUsers());
        }
    }
}
