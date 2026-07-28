package com.example.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.AnnouncementMapper;
import com.example.model.Announcement;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * AnnouncementServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("公告服务测试 - AnnouncementServiceImpl")
class AnnouncementServiceImplTest {

    @Mock
    private AnnouncementMapper announcementMapper;

    @InjectMocks
    private AnnouncementServiceImpl announcementService;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Announcement.class);
    }

    private Announcement buildAnnouncement(Integer id, String title, Integer status) {
        Announcement a = new Announcement();
        a.setId(id);
        a.setTitle(title);
        a.setContent("测试内容");
        a.setCreator("admin");
        a.setStatus(status);
        a.setCreateTime(LocalDateTime.now());
        a.setUpdateTime(LocalDateTime.now());
        return a;
    }

    // ======================== createAnnouncement() ========================

    @Nested
    @DisplayName("createAnnouncement() - 创建公告")
    class CreateAnnouncementTests {

        @Test
        @DisplayName("正常创建 → 自动设置时间和默认状态")
        void create_autoSetsTimeAndStatus() {
            Announcement input = new Announcement();
            input.setTitle("新公告");
            input.setContent("内容");

            when(announcementMapper.insert(any(Announcement.class))).thenReturn(1);

            Announcement result = announcementService.createAnnouncement(input);

            assertNotNull(result.getCreateTime());
            assertNotNull(result.getUpdateTime());
            assertEquals(1, result.getStatus()); // 默认发布
            verify(announcementMapper).insert(input);
        }

        @Test
        @DisplayName("指定 status=0 → 创建为草稿")
        void create_withDraftStatus_createsDraft() {
            Announcement input = new Announcement();
            input.setTitle("草稿");
            input.setStatus(0);

            when(announcementMapper.insert(any(Announcement.class))).thenReturn(1);

            Announcement result = announcementService.createAnnouncement(input);

            assertEquals(0, result.getStatus());
        }
    }

    // ======================== updateAnnouncement() ========================

    @Nested
    @DisplayName("updateAnnouncement() - 更新公告")
    class UpdateAnnouncementTests {

        @Test
        @DisplayName("公告存在 → 更新成功并刷新 updateTime")
        void update_existing_success() {
            Announcement announcement = buildAnnouncement(1, "旧标题", 0);
            when(announcementMapper.updateById(any(Announcement.class))).thenReturn(1);

            assertDoesNotThrow(() -> announcementService.updateAnnouncement(announcement));
            assertNotNull(announcement.getUpdateTime());
        }

        @Test
        @DisplayName("公告不存在（updateById 返回 0） → 抛出异常")
        void update_notFound_throwsException() {
            Announcement announcement = buildAnnouncement(999, "不存在", 1);
            when(announcementMapper.updateById(any(Announcement.class))).thenReturn(0);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> announcementService.updateAnnouncement(announcement));
            assertTrue(ex.getMessage().contains("999"));
        }
    }

    // ======================== deleteAnnouncement() ========================

    @Nested
    @DisplayName("deleteAnnouncement() - 删除公告")
    class DeleteAnnouncementTests {

        @Test
        @DisplayName("传入有效 ID → 调用 deleteById")
        void delete_callsDeleteById() {
            when(announcementMapper.deleteById(1)).thenReturn(1);

            announcementService.deleteAnnouncement(1);

            verify(announcementMapper).deleteById(1);
        }
    }

    // ======================== getAllAnnouncements() ========================

    @Nested
    @DisplayName("getAllAnnouncements() - 分页所有公告")
    class GetAllAnnouncementsTests {

        @Test
        @DisplayName("正常分页 → 返回公告列表")
        void normalPage_returnsAnnouncements() {
            Announcement a1 = buildAnnouncement(1, "公告1", 1);
            Announcement a2 = buildAnnouncement(2, "公告2", 0);

            when(announcementMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                    .thenAnswer(inv -> {
                        Page<Announcement> page = inv.getArgument(0);
                        page.setRecords(Arrays.asList(a1, a2));
                        page.setTotal(2);
                        return page;
                    });

            Page<Announcement> result = announcementService.getAllAnnouncements(1, 10);

            assertEquals(2, result.getTotal());
            assertEquals(2, result.getRecords().size());
        }
    }

    // ======================== getPublishedAnnouncements() ========================

    @Nested
    @DisplayName("getPublishedAnnouncements() - 已发布公告")
    class GetPublishedAnnouncementsTests {

        @Test
        @DisplayName("有已发布公告 → 返回列表")
        void hasPublished_returnsList() {
            Announcement a1 = buildAnnouncement(1, "已发布1", 1);
            Announcement a2 = buildAnnouncement(2, "已发布2", 1);

            when(announcementMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(Arrays.asList(a1, a2));

            List<Announcement> result = announcementService.getPublishedAnnouncements();

            assertEquals(2, result.size());
            assertEquals("已发布1", result.get(0).getTitle());
        }

        @Test
        @DisplayName("无已发布公告 → 返回空列表")
        void noPublished_returnsEmptyList() {
            when(announcementMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(Collections.emptyList());

            List<Announcement> result = announcementService.getPublishedAnnouncements();

            assertTrue(result.isEmpty());
        }
    }
}
