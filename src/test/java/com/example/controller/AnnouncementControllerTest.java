package com.example.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.service.AnnouncementService;
import com.example.service.OperationLogService;
import com.example.model.Announcement;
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

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AnnouncementController 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("公告控制器测试")
class AnnouncementControllerTest {

    @Mock private AnnouncementService announcementService;
    @Mock private OperationLogService operationLogService;

    @InjectMocks
    private AnnouncementController announcementController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(announcementController).build();
    }

    // ======================== createAnnouncement() ========================

    @Nested
    @DisplayName("createAnnouncement() - 创建公告")
    class CreateAnnouncementTests {

        @Test
        @DisplayName("合法数据 → 创建成功并记录日志")
        void create_validData_success() throws Exception {
            Announcement created = new Announcement();
            created.setId(1);
            created.setTitle("新公告");
            created.setStatus(1);

            when(announcementService.createAnnouncement(any(Announcement.class))).thenReturn(created);
            doNothing().when(operationLogService).log(anyString(), anyString(), anyString());

            mockMvc.perform(post("/announcements")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"新公告\",\"content\":\"内容\"}")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.title").value("新公告"));

            verify(operationLogService).log(eq("admin"), eq("CREATE_ANNOUNCEMENT"), anyString());
        }
    }

    // ======================== updateAnnouncement() ========================

    @Nested
    @DisplayName("updateAnnouncement() - 更新公告")
    class UpdateAnnouncementTests {

        @Test
        @DisplayName("公告存在 → 更新成功")
        void update_existing_success() throws Exception {
            doNothing().when(announcementService).updateAnnouncement(any(Announcement.class));
            doNothing().when(operationLogService).log(anyString(), anyString(), anyString());

            mockMvc.perform(put("/announcements")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"id\":1,\"title\":\"更新后的标题\"}")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(announcementService).updateAnnouncement(any(Announcement.class));
            verify(operationLogService).log(eq("admin"), eq("UPDATE_ANNOUNCEMENT"), contains("1"));
        }
    }

    // ======================== deleteAnnouncement() ========================

    @Nested
    @DisplayName("deleteAnnouncement() - 删除公告")
    class DeleteAnnouncementTests {

        @Test
        @DisplayName("公告存在 → 删除成功")
        void delete_existing_success() throws Exception {
            doNothing().when(announcementService).deleteAnnouncement(1);
            doNothing().when(operationLogService).log(anyString(), anyString(), anyString());

            mockMvc.perform(delete("/announcements/1")
                            .requestAttr("username", "admin"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(announcementService).deleteAnnouncement(1);
        }
    }

    // ======================== getAllAnnouncements() ========================

    @Nested
    @DisplayName("getAllAnnouncements() - 分页所有公告")
    class GetAllAnnouncementsTests {

        @Test
        @DisplayName("正常分页 → 返回公告列表")
        void normalPage_returnsList() throws Exception {
            Page<Announcement> page = new Page<>(1, 10);
            page.setRecords(Arrays.asList(new Announcement() {{
                setId(1);
                setTitle("公告1");
                setStatus(1);
            }}));
            page.setTotal(1);

            when(announcementService.getAllAnnouncements(1, 10, null)).thenReturn(page);

            mockMvc.perform(get("/announcements/admin?pageNum=1&pageSize=10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.total").value(1));
        }
    }

    // ======================== getPublishedAnnouncements() ========================

    @Nested
    @DisplayName("getPublishedAnnouncements() - 已发布公告")
    class GetPublishedAnnouncementsTests {

        @Test
        @DisplayName("有已发布公告 → 返回列表")
        void hasPublished_returnsList() throws Exception {
            Announcement a1 = new Announcement();
            a1.setId(1);
            a1.setTitle("已发布公告");
            a1.setStatus(1);

            when(announcementService.getPublishedAnnouncements())
                    .thenReturn(List.of(a1));

            mockMvc.perform(get("/announcements/published"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data[0].title").value("已发布公告"));
        }

        @Test
        @DisplayName("无已发布公告 → 返回空列表")
        void noPublished_returnsEmptyList() throws Exception {
            when(announcementService.getPublishedAnnouncements())
                    .thenReturn(List.of());

            mockMvc.perform(get("/announcements/published"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }
}
