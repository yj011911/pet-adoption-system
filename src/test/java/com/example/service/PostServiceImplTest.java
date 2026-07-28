package com.example.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.mapper.PostCommentMapper;
import com.example.mapper.PostLikeMapper;
import com.example.mapper.PostMapper;
import com.example.mapper.PostReportMapper;
import com.example.mapper.UserMapper;
import com.example.model.Post;
import com.example.model.PostComment;
import com.example.model.PostLike;
import com.example.model.PostReport;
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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * PostServiceImpl 单元测试
 * 使用 Mockito 模拟各 Mapper，不依赖真实数据库
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("发现社区服务测试 - PostServiceImpl")
class PostServiceImplTest {

    @Mock
    private PostMapper postMapper;

    @Mock
    private PostLikeMapper postLikeMapper;

    @Mock
    private PostCommentMapper postCommentMapper;

    @Mock
    private PostReportMapper postReportMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PostServiceImpl postService;

    private Post testPost;

    @BeforeEach
    void setUp() {
        // 初始化 MyBatis-Plus 的 Lambda 缓存，避免在纯 Mockito 环境下使用 LambdaQueryWrapper 时报错
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Post.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), PostLike.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), PostComment.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), PostReport.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), User.class);

        testPost = new Post();
        testPost.setId(1);
        testPost.setUsername("author");
        testPost.setType(0);
        testPost.setContent("今天带狗子去公园玩");
        testPost.setLikeCount(0);
        testPost.setCommentCount(0);
    }

    // ==================== createPost() 发布帖子 ====================

    @Nested
    @DisplayName("createPost() - 发布帖子")
    class CreatePostTests {

        @Test
        @DisplayName("合法内容 → 插入成功且计数初始化为 0")
        void createPost_valid_inserts() {
            when(postMapper.insert(any(Post.class))).thenReturn(1);

            Post post = postService.createPost("user1", 1, "求助：狗狗不吃饭怎么办", List.of("/images/a.jpg"));

            assertEquals("user1", post.getUsername());
            assertEquals(1, post.getType());
            assertEquals(0, post.getLikeCount());
            assertEquals(0, post.getCommentCount());
            assertEquals("/images/a.jpg", post.getImages());
            verify(postMapper).insert(any(Post.class));
        }

        @Test
        @DisplayName("内容为空 → 抛出 IllegalArgumentException")
        void createPost_emptyContent_throws() {
            assertThrows(IllegalArgumentException.class,
                    () -> postService.createPost("user1", 0, "   ", null));
            verify(postMapper, never()).insert(any(Post.class));
        }

        @Test
        @DisplayName("内容超 1000 字 → 抛出 IllegalArgumentException")
        void createPost_tooLongContent_throws() {
            String longContent = "字".repeat(1001);
            assertThrows(IllegalArgumentException.class,
                    () -> postService.createPost("user1", 0, longContent, null));
            verify(postMapper, never()).insert(any(Post.class));
        }

        @Test
        @DisplayName("图片超 9 张 → 抛出 IllegalArgumentException")
        void createPost_tooManyImages_throws() {
            List<String> images = Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
            assertThrows(IllegalArgumentException.class,
                    () -> postService.createPost("user1", 0, "内容", images));
            verify(postMapper, never()).insert(any(Post.class));
        }

        @Test
        @DisplayName("非法类型 → 默认归为日常分享(0)")
        void createPost_invalidType_defaultsToZero() {
            when(postMapper.insert(any(Post.class))).thenReturn(1);

            Post post = postService.createPost("user1", 9, "内容", null);

            assertEquals(0, post.getType());
        }
    }

    // ==================== toggleLike() 点赞切换 ====================

    @Nested
    @DisplayName("toggleLike() - 点赞/取消点赞")
    class ToggleLikeTests {

        @Test
        @DisplayName("未点赞 → 插入点赞记录并计数+1，返回 true")
        void toggleLike_notLiked_likes() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postLikeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
            when(postLikeMapper.insert(any(PostLike.class))).thenReturn(1);

            boolean liked = postService.toggleLike(1, "user1");

            assertTrue(liked);
            assertEquals(1, testPost.getLikeCount());
            verify(postLikeMapper).insert(any(PostLike.class));
            verify(postMapper).updateById(testPost);
        }

        @Test
        @DisplayName("已点赞 → 删除点赞记录并计数-1，返回 false")
        void toggleLike_alreadyLiked_unlikes() {
            testPost.setLikeCount(3);
            PostLike existing = new PostLike();
            existing.setId(10);
            existing.setPostId(1);
            existing.setUsername("user1");
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postLikeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

            boolean liked = postService.toggleLike(1, "user1");

            assertFalse(liked);
            assertEquals(2, testPost.getLikeCount());
            verify(postLikeMapper).deleteById(10);
            verify(postLikeMapper, never()).insert(any(PostLike.class));
        }

        @Test
        @DisplayName("帖子不存在 → 抛出 IllegalArgumentException")
        void toggleLike_postNotFound_throws() {
            when(postMapper.selectById(99)).thenReturn(null);

            assertThrows(IllegalArgumentException.class,
                    () -> postService.toggleLike(99, "user1"));
        }
    }

    // ==================== addComment() 发表评论 ====================

    @Nested
    @DisplayName("addComment() - 发表评论")
    class AddCommentTests {

        @Test
        @DisplayName("评论他人帖子 → 计数+1 并通知作者")
        void addComment_othersPost_notifiesAuthor() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postCommentMapper.insert(any(PostComment.class))).thenReturn(1);

            PostComment comment = postService.addComment(1, "user1", "好可爱！");

            assertEquals("好可爱！", comment.getContent());
            assertEquals(1, testPost.getCommentCount());
            verify(postMapper).updateById(testPost);
            verify(notificationService).notifyPostComment("author", "user1", 1);
        }

        @Test
        @DisplayName("评论自己的帖子 → 不发送通知")
        void addComment_ownPost_noNotification() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postCommentMapper.insert(any(PostComment.class))).thenReturn(1);

            postService.addComment(1, "author", "自己顶一下");

            verify(notificationService, never()).notifyPostComment(any(), any(), any());
        }

        @Test
        @DisplayName("评论内容为空 → 抛出 IllegalArgumentException")
        void addComment_emptyContent_throws() {
            assertThrows(IllegalArgumentException.class,
                    () -> postService.addComment(1, "user1", "  "));
            verify(postCommentMapper, never()).insert(any(PostComment.class));
        }

        @Test
        @DisplayName("评论中 @存在的用户 → 发送 @提醒通知")
        void addComment_withMention_notifiesMentionedUser() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postCommentMapper.insert(any(PostComment.class))).thenReturn(1);
            User user2 = new User();
            user2.setUsername("user2");
            when(userMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(user2));

            postService.addComment(1, "user1", "@user2 快来看这只狗子");

            verify(notificationService).notifyPostMention("user2", "user1", 1);
        }

        @Test
        @DisplayName("@自己或帖子作者 → 不发送 @提醒（作者已收到评论通知）")
        void addComment_mentionSelfOrAuthor_noMentionNotification() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postCommentMapper.insert(any(PostComment.class))).thenReturn(1);

            postService.addComment(1, "user1", "@user1 @author 哈哈");

            verify(userMapper, never()).selectList(any(LambdaQueryWrapper.class));
            verify(notificationService, never()).notifyPostMention(any(), any(), any());
        }
    }

    // ==================== deleteComment() 删除评论 ====================

    @Nested
    @DisplayName("deleteComment() - 删除评论")
    class DeleteCommentTests {

        private PostComment testComment;

        @BeforeEach
        void setUpComment() {
            testComment = new PostComment();
            testComment.setId(5);
            testComment.setPostId(1);
            testComment.setUsername("user1");
            testComment.setContent("评论内容");
        }

        @Test
        @DisplayName("本人删除 → 删除并同步计数")
        void deleteComment_owner_deletes() {
            testPost.setCommentCount(2);
            when(postCommentMapper.selectById(5)).thenReturn(testComment);
            when(postMapper.selectById(1)).thenReturn(testPost);

            postService.deleteComment(5, "user1", false);

            verify(postCommentMapper).deleteById(5);
            assertEquals(1, testPost.getCommentCount());
        }

        @Test
        @DisplayName("非本人且非管理员 → 抛出 IllegalArgumentException")
        void deleteComment_notOwner_throws() {
            when(postCommentMapper.selectById(5)).thenReturn(testComment);

            assertThrows(IllegalArgumentException.class,
                    () -> postService.deleteComment(5, "other", false));
            verify(postCommentMapper, never()).deleteById(5);
        }

        @Test
        @DisplayName("管理员删除他人评论 → 删除成功")
        void deleteComment_admin_deletes() {
            when(postCommentMapper.selectById(5)).thenReturn(testComment);
            when(postMapper.selectById(1)).thenReturn(testPost);

            assertDoesNotThrow(() -> postService.deleteComment(5, "admin", true));
            verify(postCommentMapper).deleteById(5);
        }
    }

    // ==================== deletePost() 删除帖子 ====================

    @Nested
    @DisplayName("deletePost() - 删除帖子")
    class DeletePostTests {

        @Test
        @DisplayName("非本人且非管理员 → 抛出 IllegalArgumentException")
        void deletePost_notOwner_throws() {
            when(postMapper.selectById(1)).thenReturn(testPost);

            assertThrows(IllegalArgumentException.class,
                    () -> postService.deletePost(1, "other", false));
            verify(postMapper, never()).deleteById(1);
        }

        @Test
        @DisplayName("本人删除 → 级联删除点赞/评论/举报")
        void deletePost_owner_cascades() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postCommentMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            postService.deletePost(1, "author", false);

            verify(postLikeMapper).delete(any(LambdaQueryWrapper.class));
            verify(postCommentMapper).delete(any(LambdaQueryWrapper.class));
            verify(postReportMapper).delete(any(LambdaQueryWrapper.class));
            verify(postMapper).deleteById(1);
        }
    }

    // ==================== submitReport() 提交举报 ====================

    @Nested
    @DisplayName("submitReport() - 提交举报")
    class SubmitReportTests {

        @Test
        @DisplayName("合法举报 → 插入待处理记录")
        void submitReport_valid_inserts() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postReportMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(postReportMapper.insert(any(PostReport.class))).thenReturn(1);

            assertDoesNotThrow(() -> postService.submitReport(0, 1, "user1", "垃圾广告"));
            verify(postReportMapper).insert(any(PostReport.class));
        }

        @Test
        @DisplayName("重复举报同一目标 → 抛出 IllegalArgumentException")
        void submitReport_duplicate_throws() {
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postReportMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> postService.submitReport(0, 1, "user1", "垃圾广告"));

            assertTrue(ex.getMessage().contains("已举报"));
            verify(postReportMapper, never()).insert(any(PostReport.class));
        }

        @Test
        @DisplayName("举报目标不存在 → 抛出 IllegalArgumentException")
        void submitReport_targetNotFound_throws() {
            when(postMapper.selectById(99)).thenReturn(null);

            assertThrows(IllegalArgumentException.class,
                    () -> postService.submitReport(0, 99, "user1", "理由"));
        }
    }

    // ==================== handleReport() 处理举报 ====================

    @Nested
    @DisplayName("handleReport() - 处理举报")
    class HandleReportTests {

        private PostReport testReport;

        @BeforeEach
        void setUpReport() {
            testReport = new PostReport();
            testReport.setId(20);
            testReport.setTargetType(0);
            testReport.setTargetId(1);
            testReport.setReporter("user1");
            testReport.setStatus(0);
        }

        @Test
        @DisplayName("action=delete → 删除帖子并标记举报已处理")
        void handleReport_delete_cascadesAndMarks() {
            when(postReportMapper.selectById(20)).thenReturn(testReport);
            when(postMapper.selectById(1)).thenReturn(testPost);
            when(postCommentMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());
            when(postReportMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(testReport));

            postService.handleReport(20, "delete", "admin");

            verify(postMapper).deleteById(1);
            assertEquals(1, testReport.getStatus());
            assertEquals("admin", testReport.getHandler());
            assertNotNull(testReport.getHandleTime());
            verify(postReportMapper).updateById(testReport);
        }

        @Test
        @DisplayName("action=ignore → 仅标记已处理，不删除内容")
        void handleReport_ignore_marksOnly() {
            when(postReportMapper.selectById(20)).thenReturn(testReport);
            when(postReportMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(testReport));

            postService.handleReport(20, "ignore", "admin");

            verify(postMapper, never()).deleteById(anyInt());
            assertEquals(1, testReport.getStatus());
        }

        @Test
        @DisplayName("举报已处理 → 抛出 IllegalArgumentException")
        void handleReport_alreadyHandled_throws() {
            testReport.setStatus(1);
            when(postReportMapper.selectById(20)).thenReturn(testReport);

            assertThrows(IllegalArgumentException.class,
                    () -> postService.handleReport(20, "delete", "admin"));
        }

        @Test
        @DisplayName("非法动作 → 抛出 IllegalArgumentException")
        void handleReport_invalidAction_throws() {
            when(postReportMapper.selectById(20)).thenReturn(testReport);

            assertThrows(IllegalArgumentException.class,
                    () -> postService.handleReport(20, "ban", "admin"));
        }
    }

    // ==================== countPendingReports() 待处理举报计数 ====================

    @Nested
    @DisplayName("countPendingReports() - 待处理举报计数")
    class CountPendingReportsTests {

        @Test
        @DisplayName("存在待处理举报 → 返回对应数量")
        void countPendingReports_returnsCount() {
            when(postReportMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(3L);

            assertEquals(3, postService.countPendingReports());
        }

        @Test
        @DisplayName("计数为 null → 返回 0")
        void countPendingReports_null_returnsZero() {
            when(postReportMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(null);

            assertEquals(0, postService.countPendingReports());
        }
    }
}
