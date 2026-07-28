package com.example.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.model.Post;
import com.example.model.PostComment;

import java.util.List;
import java.util.Map;

public interface PostService {

    /** 分页获取帖子流，sort=latest/hot，type 为空表示全部，每条附带 likedByMe */
    default Page<Map<String, Object>> getFeed(int pageNum, int pageSize, Integer type, String sort, String currentUser) {
        return getFeed(pageNum, pageSize, type, sort, null, currentUser);
    }

    /** 分页获取帖子流（可附关键词全文搜索内容/作者） */
    Page<Map<String, Object>> getFeed(int pageNum, int pageSize, Integer type, String sort, String keyword, String currentUser);

    /** 帖子详情（含评论列表） */
    Map<String, Object> getPostDetail(Integer id, String currentUser);

    /** 发布帖子：内容非空且 ≤1000 字，图片 ≤9 张 */
    Post createPost(String username, Integer type, String content, List<String> images);

    /** 删除帖子：本人或管理员，级联删除点赞/评论/相关举报 */
    void deletePost(Integer id, String username, boolean isAdmin);

    /** 点赞/取消点赞，返回操作后是否为已点赞状态 */
    boolean toggleLike(Integer postId, String username);

    /** 获取帖子的评论列表 */
    List<Map<String, Object>> getComments(Integer postId);

    /** 发表评论：内容非空且 ≤500 字 */
    PostComment addComment(Integer postId, String username, String content);

    /** 删除评论：本人或管理员 */
    void deleteComment(Integer commentId, String username, boolean isAdmin);

    /** 提交举报：目标存在性校验，同一用户对同一目标去重 */
    void submitReport(Integer targetType, Integer targetId, String reporter, String reason);

    /** 管理员分页查询帖子（可按关键字模糊搜内容/作者） */
    Page<Map<String, Object>> getAdminPosts(int pageNum, int pageSize, String keyword);

    /** 管理员分页查询帖子评论 */
    Page<Map<String, Object>> getAdminComments(int pageNum, int pageSize);

    /** 管理员分页查询举报（status 为空表示全部） */
    Page<Map<String, Object>> getReports(int pageNum, int pageSize, Integer status);

    /** 待处理举报数量（管理端角标） */
    long countPendingReports();

    /** 处理举报：action=delete 删除目标内容并标记相关举报已处理 / ignore 仅标记已处理 */
    void handleReport(Integer reportId, String action, String handler);
}
