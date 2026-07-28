package com.example.service;

import com.example.mapper.AdoptionMapper;
import com.example.mapper.PetMapper;
import com.example.mapper.PostCommentMapper;
import com.example.mapper.PostMapper;
import com.example.mapper.UserMapper;
import com.example.model.Adoption;
import com.example.model.Pet;
import com.example.model.Post;
import com.example.model.PostComment;
import com.example.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * StatsServiceImpl 单元测试
 * 使用 Mockito 模拟各 Mapper，验证数据大屏聚合逻辑
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("数据大屏统计服务测试 - StatsServiceImpl")
class StatsServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private PetMapper petMapper;

    @Mock
    private AdoptionMapper adoptionMapper;

    @Mock
    private PostMapper postMapper;

    @Mock
    private PostCommentMapper postCommentMapper;

    @InjectMocks
    private StatsServiceImpl statsService;

    private User user(String username, LocalDateTime createTime) {
        User u = new User();
        u.setUsername(username);
        u.setCreateTime(createTime);
        return u;
    }

    private Pet pet(int id, String species) {
        Pet p = new Pet();
        p.setId(id);
        p.setSpecies(species);
        return p;
    }

    private Adoption adoption(int petId, Integer status, LocalDateTime createTime) {
        Adoption a = new Adoption();
        a.setPetId(petId);
        a.setStatus(status);
        a.setCreateTime(createTime);
        return a;
    }

    private Post post(int id, String username, Integer type, int likes, int comments, LocalDateTime createTime) {
        Post p = new Post();
        p.setId(id);
        p.setUsername(username);
        p.setType(type);
        p.setContent("帖子内容" + id);
        p.setLikeCount(likes);
        p.setCommentCount(comments);
        p.setCreateTime(createTime);
        return p;
    }

    private PostComment comment(String username) {
        PostComment c = new PostComment();
        c.setUsername(username);
        return c;
    }

    @Test
    @DisplayName("summary 指标卡：总量、待领养、今日新增计算正确")
    void dashboard_summary_countsCorrectly() {
        LocalDateTime today = LocalDate.now().atTime(10, 0);
        LocalDateTime lastWeek = LocalDateTime.now().minusDays(7);

        when(userMapper.selectList(null)).thenReturn(List.of(
                user("u1", today), user("u2", lastWeek)));
        when(petMapper.selectList(null)).thenReturn(List.of(
                pet(1, "狗"), pet(2, "猫"), pet(3, "狗")));
        // 宠物1 被领养成功；宠物2 申请被拒
        when(adoptionMapper.selectList(null)).thenReturn(List.of(
                adoption(1, 1, lastWeek), adoption(2, 2, lastWeek)));
        when(postMapper.selectList(null)).thenReturn(List.of(
                post(1, "u1", 0, 3, 1, today)));
        when(postCommentMapper.selectList(null)).thenReturn(List.of(
                comment("u1"), comment("u2")));

        Map<String, Object> dashboard = statsService.getDashboard();
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) dashboard.get("summary");

        assertEquals(2, summary.get("totalUsers"));
        assertEquals(3, summary.get("totalPets"));
        assertEquals(2, summary.get("availablePets"));   // 3 - 1 已领养
        assertEquals(1L, summary.get("approvedAdoptions"));
        assertEquals(1, summary.get("totalPosts"));
        assertEquals(2, summary.get("totalComments"));
        assertEquals(1L, summary.get("todayNewUsers"));
        assertEquals(1L, summary.get("todayNewPosts"));
    }

    @Test
    @DisplayName("trend30d：固定返回 30 天且缺失日期补 0")
    void dashboard_trend30d_fillsMissingDays() {
        when(userMapper.selectList(null)).thenReturn(List.of(
                user("u1", LocalDateTime.now())));
        when(petMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(adoptionMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postCommentMapper.selectList(null)).thenReturn(Collections.emptyList());

        Map<String, Object> dashboard = statsService.getDashboard();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> trend = (List<Map<String, Object>>) dashboard.get("trend30d");

        assertEquals(30, trend.size());
        // 最后一天是今天，包含 1 个新用户
        Map<String, Object> lastDay = trend.get(29);
        assertEquals(1L, lastDay.get("newUsers"));
        assertEquals(0L, lastDay.get("newPosts"));
        // 第一天（29 天前）补 0
        Map<String, Object> firstDay = trend.get(0);
        assertEquals(0L, firstDay.get("newUsers"));
        assertEquals(0L, firstDay.get("newAdoptions"));
    }

    @Test
    @DisplayName("超过 30 天的历史数据不计入趋势")
    void dashboard_trend30d_excludesOldData() {
        when(userMapper.selectList(null)).thenReturn(List.of(
                user("u1", LocalDateTime.now().minusDays(60))));
        when(petMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(adoptionMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postCommentMapper.selectList(null)).thenReturn(Collections.emptyList());

        Map<String, Object> dashboard = statsService.getDashboard();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> trend = (List<Map<String, Object>>) dashboard.get("trend30d");

        long total = trend.stream().mapToLong(d -> (Long) d.get("newUsers")).sum();
        assertEquals(0, total);
    }

    @Test
    @DisplayName("hotPosts：按点赞+评论合计降序取 TOP5")
    void dashboard_hotPosts_sortedByScore() {
        LocalDateTime now = LocalDateTime.now();
        when(userMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(petMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(adoptionMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postMapper.selectList(null)).thenReturn(List.of(
                post(1, "u1", 0, 1, 1, now),   // 分数 2
                post(2, "u2", 0, 5, 3, now),   // 分数 8
                post(3, "u3", 1, 0, 0, now),   // 分数 0
                post(4, "u4", 0, 4, 0, now),   // 分数 4
                post(5, "u5", 1, 2, 1, now),   // 分数 3
                post(6, "u6", 0, 9, 9, now))); // 分数 18
        when(postCommentMapper.selectList(null)).thenReturn(Collections.emptyList());

        Map<String, Object> dashboard = statsService.getDashboard();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> hotPosts = (List<Map<String, Object>>) dashboard.get("hotPosts");

        assertEquals(5, hotPosts.size());
        assertEquals(6, hotPosts.get(0).get("id"));
        assertEquals(2, hotPosts.get(1).get("id"));
        assertEquals(4, hotPosts.get(2).get("id"));
        // 分数最低的帖子 3 被挤出 TOP5
        assertTrue(hotPosts.stream().noneMatch(p -> Integer.valueOf(3).equals(p.get("id"))));
    }

    @Test
    @DisplayName("activeUsers：发帖+评论合计降序取 TOP5")
    void dashboard_activeUsers_combinesPostsAndComments() {
        LocalDateTime now = LocalDateTime.now();
        when(userMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(petMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(adoptionMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postMapper.selectList(null)).thenReturn(List.of(
                post(1, "alice", 0, 0, 0, now),
                post(2, "alice", 0, 0, 0, now),
                post(3, "bob", 1, 0, 0, now)));
        when(postCommentMapper.selectList(null)).thenReturn(List.of(
                comment("bob"), comment("bob"), comment("bob"), comment("carol")));

        Map<String, Object> dashboard = statsService.getDashboard();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> activeUsers = (List<Map<String, Object>>) dashboard.get("activeUsers");

        assertEquals(3, activeUsers.size());
        assertEquals("bob", activeUsers.get(0).get("username"));   // 1 帖 + 3 评论 = 4
        assertEquals(4L, activeUsers.get(0).get("total"));
        assertEquals("alice", activeUsers.get(1).get("username")); // 2 帖 = 2
        assertEquals("carol", activeUsers.get(2).get("username")); // 1 评论 = 1
    }

    @Test
    @DisplayName("空数据：各区块返回空集合或 0，不抛异常")
    void dashboard_emptyData_noErrors() {
        when(userMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(petMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(adoptionMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postMapper.selectList(null)).thenReturn(Collections.emptyList());
        when(postCommentMapper.selectList(null)).thenReturn(Collections.emptyList());

        Map<String, Object> dashboard = statsService.getDashboard();

        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) dashboard.get("summary");
        assertEquals(0, summary.get("totalUsers"));
        assertEquals(0, summary.get("availablePets"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> adoptionStatus = (List<Map<String, Object>>) dashboard.get("adoptionStatus");
        assertEquals(4, adoptionStatus.size()); // 四种状态固定返回
        assertTrue(((List<?>) dashboard.get("hotPosts")).isEmpty());
        assertTrue(((List<?>) dashboard.get("activeUsers")).isEmpty());
    }
}
