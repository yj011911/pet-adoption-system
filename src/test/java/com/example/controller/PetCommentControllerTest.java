package com.example.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.PetCommentMapper;
import com.example.mapper.PetMapper;
import com.example.model.Pet;
import com.example.model.PetComment;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * PetCommentController 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("评论控制器测试")
class PetCommentControllerTest {

    @Mock private PetCommentMapper commentMapper;
    @Mock private PetMapper petMapper;

    @InjectMocks
    private PetCommentController commentController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), PetComment.class);
        mockMvc = MockMvcBuilders.standaloneSetup(commentController).build();
    }

    private PetComment buildComment(Integer id, Integer petId, String username, String content) {
        PetComment c = new PetComment();
        c.setId(id);
        c.setPetId(petId);
        c.setUsername(username);
        c.setContent(content);
        c.setCreateTime(LocalDateTime.now());
        return c;
    }

    // ======================== getPetComments() ========================

    @Nested
    @DisplayName("getPetComments() - 获取宠物评论")
    class GetPetCommentsTests {

        @Test
        @DisplayName("有评论 → 返回评论列表")
        void hasComments_returnsList() throws Exception {
            PetComment c1 = buildComment(1, 10, "user1", "好可爱！");
            PetComment c2 = buildComment(2, 10, "user2", "想领养");

            when(commentMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of(c1, c2));

            mockMvc.perform(get("/comments/pet/10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0].username").value("user1"))
                    .andExpect(jsonPath("$.data[1].content").value("想领养"));
        }

        @Test
        @DisplayName("无评论 → 返回空列表")
        void noComments_returnsEmptyList() throws Exception {
            when(commentMapper.selectList(any(LambdaQueryWrapper.class)))
                    .thenReturn(List.of());

            mockMvc.perform(get("/comments/pet/10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    // ======================== addComment() ========================

    @Nested
    @DisplayName("addComment() - 发表评论")
    class AddCommentTests {

        @Test
        @DisplayName("正常发表 → 返回成功")
        void add_validContent_success() throws Exception {
            when(commentMapper.insert(any(PetComment.class))).thenReturn(1);

            mockMvc.perform(post("/comments/pet/10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"好可爱的猫！\"}")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value("评论成功"));
        }

        @Test
        @DisplayName("内容为空 → 返回错误")
        void add_emptyContent_returnsError() throws Exception {
            mockMvc.perform(post("/comments/pet/10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"\"}")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("评论内容不能为空"));

            verify(commentMapper, never()).insert(any(PetComment.class));
        }

        @Test
        @DisplayName("内容超 500 字 → 返回错误")
        void add_tooLongContent_returnsError() throws Exception {
            String longContent = "a".repeat(501);

            mockMvc.perform(post("/comments/pet/10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"" + longContent + "\"}")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("评论内容不能超过500字"));
        }
    }

    // ======================== deleteComment() ========================

    @Nested
    @DisplayName("deleteComment() - 删除自己的评论")
    class DeleteCommentTests {

        @Test
        @DisplayName("删除自己的评论 → 成功")
        void deleteOwn_success() throws Exception {
            PetComment comment = buildComment(1, 10, "user1", "我的评论");
            when(commentMapper.selectById(1)).thenReturn(comment);
            when(commentMapper.deleteById(1)).thenReturn(1);

            mockMvc.perform(delete("/comments/1")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value("评论已删除"));
        }

        @Test
        @DisplayName("删除他人的评论 → 返回错误")
        void deleteOthers_returnsError() throws Exception {
            PetComment comment = buildComment(1, 10, "otheruser", "别人的评论");
            when(commentMapper.selectById(1)).thenReturn(comment);

            mockMvc.perform(delete("/comments/1")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("只能删除自己的评论"));

            verify(commentMapper, never()).deleteById(any(PetComment.class));
        }

        @Test
        @DisplayName("评论不存在 → 返回错误")
        void delete_notFound_returnsError() throws Exception {
            when(commentMapper.selectById(999)).thenReturn(null);

            mockMvc.perform(delete("/comments/999")
                            .requestAttr("username", "user1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("评论不存在"));
        }
    }

    // ======================== adminDeleteComment() ========================

    @Nested
    @DisplayName("adminDeleteComment() - 管理员删除评论")
    class AdminDeleteCommentTests {

        @Test
        @DisplayName("评论存在 → 管理员删除成功（standalone 下 @PreAuthorize 不生效）")
        void adminDelete_existing_success() throws Exception {
            PetComment comment = buildComment(1, 10, "user1", "违规内容");
            when(commentMapper.selectById(1)).thenReturn(comment);
            when(commentMapper.deleteById(1)).thenReturn(1);

            mockMvc.perform(delete("/comments/admin/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value("评论已删除"));
        }

        @Test
        @DisplayName("评论不存在 → 返回错误")
        void adminDelete_notFound_returnsError() throws Exception {
            when(commentMapper.selectById(999)).thenReturn(null);

            mockMvc.perform(delete("/comments/admin/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("评论不存在"));
        }
    }

    // ======================== getAllComments() ========================

    @Nested
    @DisplayName("getAllComments() - 管理员分页所有评论")
    class GetAllCommentsTests {

        @Test
        @DisplayName("有评论 → 返回含宠物名称的分页列表")
        void hasComments_returnsPageWithPetName() throws Exception {
            PetComment c = buildComment(1, 10, "user1", "评论内容");

            when(commentMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                    .thenAnswer(inv -> {
                        Page<PetComment> page = inv.getArgument(0);
                        page.setRecords(List.of(c));
                        page.setTotal(1);
                        return page;
                    });
            when(petMapper.selectById(10)).thenReturn(new Pet() {{
                setId(10);
                setName("旺财");
            }});

            mockMvc.perform(get("/comments/admin?pageNum=1&pageSize=10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records[0].petName").value("旺财"))
                    .andExpect(jsonPath("$.data.records[0].username").value("user1"));
        }
    }
}
