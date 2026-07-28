package com.example.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.Result;
import com.example.model.Post;
import com.example.model.PostComment;
import com.example.service.ImageStorageService;
import com.example.service.OperationLogService;
import com.example.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/posts")
@Tag(name = "发现社区模块", description = "帖子发布、点赞、评论、举报及后台管理")
public class PostController {

    @Autowired
    private PostService postService;

    @Autowired
    private ImageStorageService imageStorageService;

    @Autowired
    private OperationLogService operationLogService;

    /** 当前请求是否为管理员（由 JwtAuthenticationFilter 写入 SecurityContext） */
    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    //========================== 管理端接口（必须放在前面） ==========================

    @GetMapping("/admin/list")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "分页查询所有帖子（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回分页帖子列表"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Page<Map<String, Object>>> getAdminPosts(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "15") @RequestParam(defaultValue = "15") int pageSize,
            @Parameter(description = "关键字（内容/作者）") @RequestParam(required = false) String keyword) {
        return Result.success(postService.getAdminPosts(pageNum, pageSize, keyword));
    }

    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除帖子（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "帖子已删除"),
        @ApiResponse(responseCode = "400", description = "帖子不存在"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<String> adminDeletePost(@Parameter(description = "帖子 ID", example = "1") @PathVariable Integer id,
                                          HttpServletRequest request) {
        String operator = (String) request.getAttribute("username");
        postService.deletePost(id, operator, true);
        operationLogService.log(operator, "DELETE_POST", "管理员删除帖子 #" + id);
        return Result.success("帖子已删除");
    }

    @GetMapping("/admin/comments")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "分页查询所有帖子评论（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回分页评论列表（含所属帖子摘要）"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Page<Map<String, Object>>> getAdminComments(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "20") @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(postService.getAdminComments(pageNum, pageSize));
    }

    @DeleteMapping("/admin/comments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除帖子评论（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "评论已删除"),
        @ApiResponse(responseCode = "400", description = "评论不存在"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<String> adminDeleteComment(@Parameter(description = "评论 ID", example = "1") @PathVariable Integer id,
                                             HttpServletRequest request) {
        String operator = (String) request.getAttribute("username");
        postService.deleteComment(id, operator, true);
        operationLogService.log(operator, "DELETE_POST_COMMENT", "管理员删除帖子评论 #" + id);
        return Result.success("评论已删除");
    }

    @GetMapping("/admin/reports")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "分页查询举报（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回分页举报列表（含目标内容预览）"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Page<Map<String, Object>>> getReports(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "15") @RequestParam(defaultValue = "15") int pageSize,
            @Parameter(description = "处理状态: 0-待处理, 1-已处理，不传为全部") @RequestParam(required = false) Integer status) {
        return Result.success(postService.getReports(pageNum, pageSize, status));
    }

    @GetMapping("/admin/reports/pending-count")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "待处理举报数量（管理端角标）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回待处理举报数量"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Long> getPendingReportCount() {
        return Result.success(postService.countPendingReports());
    }

    @PutMapping("/admin/reports/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "处理举报（管理员）：delete-删除内容 / ignore-忽略")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "处理成功"),
        @ApiResponse(responseCode = "400", description = "举报不存在/已处理/动作不合法"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<String> handleReport(@Parameter(description = "举报 ID", example = "1") @PathVariable Integer id,
                                       @RequestBody Map<String, String> data,
                                       HttpServletRequest request) {
        String action = data.get("action");
        String operator = (String) request.getAttribute("username");
        postService.handleReport(id, action, operator);
        operationLogService.log(operator, "HANDLE_POST_REPORT",
                "处理举报 #" + id + "（" + ("delete".equals(action) ? "删除内容" : "忽略") + "）");
        return Result.success("处理完成");
    }

    //========================== 用户端接口 ==========================

    @GetMapping
    @Operation(summary = "分页获取帖子流")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回分页帖子列表（含作者信息、likedByMe）"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期")
    })
    public Result<Page<Map<String, Object>>> getFeed(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") int pageSize,
            @Parameter(description = "帖子类型: 0-日常分享, 1-求助，不传为全部") @RequestParam(required = false) Integer type,
            @Parameter(description = "排序: latest-最新, hot-最热", example = "latest") @RequestParam(defaultValue = "latest") String sort,
            @Parameter(description = "关键词（全文搜索内容/作者）") @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(postService.getFeed(pageNum, pageSize, type, sort, keyword, username));
    }

    @GetMapping("/{id}")
    @Operation(summary = "帖子详情（含评论列表）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回帖子详情"),
        @ApiResponse(responseCode = "400", description = "帖子不存在")
    })
    public Result<Map<String, Object>> getPostDetail(@Parameter(description = "帖子 ID", example = "1") @PathVariable Integer id,
                                                     HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(postService.getPostDetail(id, username));
    }

    @PostMapping
    @Operation(summary = "发布帖子")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "发布成功"),
        @ApiResponse(responseCode = "400", description = "内容为空/超1000字/图片超9张")
    })
    @SuppressWarnings("unchecked")
    public Result<Post> createPost(@RequestBody Map<String, Object> data, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Integer type = (data.get("type") instanceof Number) ? ((Number) data.get("type")).intValue() : null;
        String content = (String) data.get("content");
        List<String> images = (data.get("images") instanceof List) ? (List<String>) data.get("images") : null;
        Post post = postService.createPost(username, type, content, images);
        operationLogService.log(username, "CREATE_POST", "发布帖子 #" + post.getId());
        return Result.success(post);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除帖子（本人或管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "帖子已删除"),
        @ApiResponse(responseCode = "400", description = "帖子不存在/只能删除自己的帖子")
    })
    public Result<String> deletePost(@Parameter(description = "帖子 ID", example = "1") @PathVariable Integer id,
                                     HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        postService.deletePost(id, username, isAdmin());
        return Result.success("帖子已删除");
    }

    @PostMapping("/{id}/like")
    @Operation(summary = "点赞/取消点赞")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回操作后是否为已点赞状态"),
        @ApiResponse(responseCode = "400", description = "帖子不存在")
    })
    public Result<Boolean> toggleLike(@Parameter(description = "帖子 ID", example = "1") @PathVariable Integer id,
                                      HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(postService.toggleLike(id, username));
    }

    @GetMapping("/{id}/comments")
    @Operation(summary = "获取帖子的评论列表")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回评论列表")
    })
    public Result<List<Map<String, Object>>> getComments(@Parameter(description = "帖子 ID", example = "1") @PathVariable Integer id) {
        return Result.success(postService.getComments(id));
    }

    @PostMapping("/{id}/comments")
    @Operation(summary = "发表评论")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "评论成功"),
        @ApiResponse(responseCode = "400", description = "内容为空/超500字/帖子不存在")
    })
    public Result<PostComment> addComment(@Parameter(description = "帖子 ID", example = "1") @PathVariable Integer id,
                                          @RequestBody Map<String, String> data,
                                          HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(postService.addComment(id, username, data.get("content")));
    }

    @DeleteMapping("/comments/{id}")
    @Operation(summary = "删除评论（本人或管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "评论已删除"),
        @ApiResponse(responseCode = "400", description = "评论不存在/只能删除自己的评论")
    })
    public Result<String> deleteComment(@Parameter(description = "评论 ID", example = "1") @PathVariable Integer id,
                                        HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        postService.deleteComment(id, username, isAdmin());
        return Result.success("评论已删除");
    }

    @PostMapping("/report")
    @Operation(summary = "举报帖子/评论")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "举报已提交"),
        @ApiResponse(responseCode = "400", description = "目标不存在/重复举报")
    })
    public Result<String> submitReport(@RequestBody Map<String, Object> data, HttpServletRequest request) {
        String reporter = (String) request.getAttribute("username");
        Integer targetType = (data.get("targetType") instanceof Number) ? ((Number) data.get("targetType")).intValue() : null;
        Integer targetId = (data.get("targetId") instanceof Number) ? ((Number) data.get("targetId")).intValue() : null;
        String reason = (String) data.get("reason");
        postService.submitReport(targetType, targetId, reporter, reason);
        return Result.success("举报已提交，感谢你的反馈");
    }

    @PostMapping("/upload-image")
    @Operation(summary = "上传帖子图片（普通用户可用）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "上传成功，返回图片路径"),
        @ApiResponse(responseCode = "400", description = "文件过大/格式不支持")
    })
    public Result<String> uploadPostImage(@RequestParam("file") MultipartFile file) {
        return Result.success(imageStorageService.store(file));
    }
}
