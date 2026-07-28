package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class PostServiceImpl implements PostService {

    /** 评论中 @用户名 的匹配规则（字母/数字/下划线/中文） */
    private static final Pattern MENTION_PATTERN = Pattern.compile("@([A-Za-z0-9_\\u4e00-\\u9fa5]{1,50})");

    @Autowired
    private PostMapper postMapper;

    @Autowired
    private PostLikeMapper postLikeMapper;

    @Autowired
    private PostCommentMapper postCommentMapper;

    @Autowired
    private PostReportMapper postReportMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired(required = false)
    private NotificationService notificationService;

    /** 全文搜索开关：true 时用 MySQL ngram 全文索引，关闭或关键词过短时回退 LIKE */
    @org.springframework.beans.factory.annotation.Value("${app.search.fulltext:false}")
    private boolean fulltextEnabled;

    /**
     * 帖子关键词搜索：内容走 MATCH(content) 全文索引（ngram 分词，最小 2 字），
     * 作者名保持 LIKE；开关关闭或关键词过短时内容也回退 LIKE
     */
    private void applyKeyword(LambdaQueryWrapper<Post> wrapper, String keyword) {
        String kw = keyword.trim();
        if (fulltextEnabled && kw.codePointCount(0, kw.length()) >= 2) {
            wrapper.and(w -> w.apply("MATCH(content) AGAINST({0})", kw).or().like(Post::getUsername, kw));
        } else {
            wrapper.and(w -> w.like(Post::getContent, kw).or().like(Post::getUsername, kw));
        }
    }

    // ==================== 帖子流 ====================

    @Override
    public Page<Map<String, Object>> getFeed(int pageNum, int pageSize, Integer type, String sort, String keyword, String currentUser) {
        Page<Post> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        if (type != null) {
            wrapper.eq(Post::getType, type);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            applyKeyword(wrapper, keyword);
        }
        if ("hot".equals(sort)) {
            wrapper.orderByDesc(Post::getLikeCount).orderByDesc(Post::getCommentCount).orderByDesc(Post::getCreateTime);
        } else {
            wrapper.orderByDesc(Post::getCreateTime);
        }
        Page<Post> postPage = postMapper.selectPage(page, wrapper);

        List<Map<String, Object>> records = buildPostItems(postPage.getRecords(), currentUser);
        Page<Map<String, Object>> resultPage = new Page<>(pageNum, pageSize, postPage.getTotal());
        resultPage.setRecords(records);
        return resultPage;
    }

    @Override
    public Map<String, Object> getPostDetail(Integer id, String currentUser) {
        Post post = postMapper.selectById(id);
        if (post == null) {
            throw new IllegalArgumentException("帖子不存在或已被删除");
        }
        Map<String, Object> item = buildPostItems(List.of(post), currentUser).get(0);
        item.put("comments", getComments(id));
        return item;
    }

    /** 组装帖子展示数据：作者昵称/头像、图片数组、likedByMe */
    private List<Map<String, Object>> buildPostItems(List<Post> posts, String currentUser) {
        List<Map<String, Object>> records = new ArrayList<>();
        if (posts == null || posts.isEmpty()) {
            return records;
        }

        // 批量查作者信息
        Set<String> usernames = posts.stream().map(Post::getUsername).collect(Collectors.toSet());
        Map<String, User> userMap = new HashMap<>();
        try {
            LambdaQueryWrapper<User> uw = new LambdaQueryWrapper<>();
            uw.in(User::getUsername, usernames);
            for (User u : userMapper.selectList(uw)) {
                userMap.put(u.getUsername(), u);
            }
        } catch (Exception ignored) {
        }

        // 批量查当前用户的点赞记录
        Set<Integer> likedIds = new HashSet<>();
        if (currentUser != null) {
            List<Integer> postIds = posts.stream().map(Post::getId).collect(Collectors.toList());
            try {
                LambdaQueryWrapper<PostLike> lw = new LambdaQueryWrapper<>();
                lw.eq(PostLike::getUsername, currentUser).in(PostLike::getPostId, postIds);
                for (PostLike like : postLikeMapper.selectList(lw)) {
                    likedIds.add(like.getPostId());
                }
            } catch (Exception ignored) {
            }
        }

        for (Post p : posts) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId());
            item.put("username", p.getUsername());
            item.put("type", p.getType());
            item.put("content", p.getContent());
            item.put("images", parseImages(p.getImages()));
            item.put("likeCount", p.getLikeCount() == null ? 0 : p.getLikeCount());
            item.put("commentCount", p.getCommentCount() == null ? 0 : p.getCommentCount());
            item.put("createTime", p.getCreateTime());
            item.put("likedByMe", likedIds.contains(p.getId()));
            User author = userMap.get(p.getUsername());
            item.put("nickname", author != null && author.getNickname() != null ? author.getNickname() : p.getUsername());
            item.put("avatar", author != null ? author.getAvatar() : null);
            records.add(item);
        }
        return records;
    }

    private List<String> parseImages(String images) {
        if (images == null || images.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(images.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    // ==================== 发帖 / 删帖 ====================

    @Override
    public Post createPost(String username, Integer type, String content, List<String> images) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("帖子内容不能为空！");
        }
        if (content.length() > 1000) {
            throw new IllegalArgumentException("帖子内容不能超过 1000 字！");
        }
        if (images != null && images.size() > 9) {
            throw new IllegalArgumentException("图片最多上传 9 张！");
        }
        if (type == null || (type != 0 && type != 1)) {
            type = 0;
        }

        Post post = new Post();
        post.setUsername(username);
        post.setType(type);
        post.setContent(content.trim());
        post.setImages(images == null || images.isEmpty() ? null : String.join(",", images));
        post.setLikeCount(0);
        post.setCommentCount(0);
        postMapper.insert(post);
        return post;
    }

    @Override
    @Transactional
    public void deletePost(Integer id, String username, boolean isAdmin) {
        Post post = postMapper.selectById(id);
        if (post == null) {
            throw new IllegalArgumentException("帖子不存在或已被删除");
        }
        if (!isAdmin && !post.getUsername().equals(username)) {
            throw new IllegalArgumentException("只能删除自己的帖子");
        }

        // 级联删除点赞、评论、相关举报
        postLikeMapper.delete(new LambdaQueryWrapper<PostLike>().eq(PostLike::getPostId, id));
        // 帖子下评论的举报也一并清理
        List<PostComment> comments = postCommentMapper.selectList(
                new LambdaQueryWrapper<PostComment>().eq(PostComment::getPostId, id));
        if (!comments.isEmpty()) {
            List<Integer> commentIds = comments.stream().map(PostComment::getId).collect(Collectors.toList());
            postReportMapper.delete(new LambdaQueryWrapper<PostReport>()
                    .eq(PostReport::getTargetType, 1).in(PostReport::getTargetId, commentIds));
        }
        postCommentMapper.delete(new LambdaQueryWrapper<PostComment>().eq(PostComment::getPostId, id));
        postReportMapper.delete(new LambdaQueryWrapper<PostReport>()
                .eq(PostReport::getTargetType, 0).eq(PostReport::getTargetId, id));
        postMapper.deleteById(id);
    }

    // ==================== 点赞 ====================

    @Override
    @Transactional
    public boolean toggleLike(Integer postId, String username) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new IllegalArgumentException("帖子不存在或已被删除");
        }

        LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostLike::getPostId, postId).eq(PostLike::getUsername, username);
        PostLike existing = postLikeMapper.selectOne(wrapper);

        int likeCount = post.getLikeCount() == null ? 0 : post.getLikeCount();
        boolean liked;
        if (existing != null) {
            // 取消点赞
            postLikeMapper.deleteById(existing.getId());
            post.setLikeCount(Math.max(0, likeCount - 1));
            liked = false;
        } else {
            PostLike like = new PostLike();
            like.setPostId(postId);
            like.setUsername(username);
            postLikeMapper.insert(like);
            post.setLikeCount(likeCount + 1);
            liked = true;
        }
        postMapper.updateById(post);
        return liked;
    }

    // ==================== 评论 ====================

    @Override
    public List<Map<String, Object>> getComments(Integer postId) {
        LambdaQueryWrapper<PostComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostComment::getPostId, postId).orderByAsc(PostComment::getCreateTime);
        List<PostComment> comments = postCommentMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (PostComment c : comments) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("username", c.getUsername());
            item.put("content", c.getContent());
            item.put("createTime", c.getCreateTime());
            result.add(item);
        }
        return result;
    }

    @Override
    @Transactional
    public PostComment addComment(Integer postId, String username, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("评论内容不能为空！");
        }
        if (content.length() > 500) {
            throw new IllegalArgumentException("评论内容不能超过 500 字！");
        }
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new IllegalArgumentException("帖子不存在或已被删除");
        }

        PostComment comment = new PostComment();
        comment.setPostId(postId);
        comment.setUsername(username);
        comment.setContent(content.trim());
        postCommentMapper.insert(comment);

        int commentCount = post.getCommentCount() == null ? 0 : post.getCommentCount();
        post.setCommentCount(commentCount + 1);
        postMapper.updateById(post);

        // 评论他人帖子时通知作者（通知失败不影响评论成功）
        if (!username.equals(post.getUsername())) {
            try {
                if (notificationService != null) {
                    notificationService.notifyPostComment(post.getUsername(), username, postId);
                }
            } catch (Exception ignored) {
            }
        }

        // 解析评论中的 @用户名 并通知被@的用户（失败不影响评论成功）
        notifyMentions(comment.getContent(), username, post.getUsername(), postId);
        return comment;
    }

    /** 提取 @用户名，校验用户存在后逐个通知；排除评论者自己和已收到评论通知的帖子作者 */
    private void notifyMentions(String content, String commenter, String postAuthor, Integer postId) {
        if (notificationService == null || content == null) {
            return;
        }
        Set<String> mentioned = new LinkedHashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(content);
        while (matcher.find()) {
            mentioned.add(matcher.group(1));
        }
        mentioned.remove(commenter);
        mentioned.remove(postAuthor);
        if (mentioned.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(User::getUsername, mentioned);
        for (User user : userMapper.selectList(wrapper)) {
            try {
                notificationService.notifyPostMention(user.getUsername(), commenter, postId);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    @Transactional
    public void deleteComment(Integer commentId, String username, boolean isAdmin) {
        PostComment comment = postCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new IllegalArgumentException("评论不存在或已被删除");
        }
        if (!isAdmin && !comment.getUsername().equals(username)) {
            throw new IllegalArgumentException("只能删除自己的评论");
        }

        postCommentMapper.deleteById(commentId);
        // 清理该评论的举报记录
        postReportMapper.delete(new LambdaQueryWrapper<PostReport>()
                .eq(PostReport::getTargetType, 1).eq(PostReport::getTargetId, commentId));

        // 同步帖子评论计数
        Post post = postMapper.selectById(comment.getPostId());
        if (post != null) {
            int commentCount = post.getCommentCount() == null ? 0 : post.getCommentCount();
            post.setCommentCount(Math.max(0, commentCount - 1));
            postMapper.updateById(post);
        }
    }

    // ==================== 举报 ====================

    @Override
    public void submitReport(Integer targetType, Integer targetId, String reporter, String reason) {
        if (targetType == null || (targetType != 0 && targetType != 1)) {
            throw new IllegalArgumentException("举报目标类型不合法");
        }
        // 目标存在性校验
        if (targetType == 0) {
            if (postMapper.selectById(targetId) == null) {
                throw new IllegalArgumentException("帖子不存在或已被删除");
            }
        } else {
            if (postCommentMapper.selectById(targetId) == null) {
                throw new IllegalArgumentException("评论不存在或已被删除");
            }
        }

        // 同一用户对同一目标的待处理举报去重
        LambdaQueryWrapper<PostReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostReport::getTargetType, targetType)
                .eq(PostReport::getTargetId, targetId)
                .eq(PostReport::getReporter, reporter)
                .eq(PostReport::getStatus, 0);
        if (postReportMapper.selectCount(wrapper) > 0) {
            throw new IllegalArgumentException("您已举报过该内容，请等待管理员处理");
        }

        PostReport report = new PostReport();
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReporter(reporter);
        report.setReason(reason == null || reason.trim().isEmpty() ? null : reason.trim());
        report.setStatus(0);
        postReportMapper.insert(report);
    }

    // ==================== 管理端 ====================

    @Override
    public Page<Map<String, Object>> getAdminPosts(int pageNum, int pageSize, String keyword) {
        Page<Post> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            applyKeyword(wrapper, keyword);
        }
        wrapper.orderByDesc(Post::getCreateTime);
        Page<Post> postPage = postMapper.selectPage(page, wrapper);

        List<Map<String, Object>> records = buildPostItems(postPage.getRecords(), null);
        Page<Map<String, Object>> resultPage = new Page<>(pageNum, pageSize, postPage.getTotal());
        resultPage.setRecords(records);
        return resultPage;
    }

    @Override
    public Page<Map<String, Object>> getAdminComments(int pageNum, int pageSize) {
        Page<PostComment> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PostComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(PostComment::getCreateTime);
        Page<PostComment> commentPage = postCommentMapper.selectPage(page, wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (PostComment c : commentPage.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("postId", c.getPostId());
            item.put("username", c.getUsername());
            item.put("content", c.getContent());
            item.put("createTime", c.getCreateTime());
            Post post = postMapper.selectById(c.getPostId());
            item.put("postContent", post != null ? summary(post.getContent()) : "帖子已删除");
            records.add(item);
        }
        Page<Map<String, Object>> resultPage = new Page<>(pageNum, pageSize, commentPage.getTotal());
        resultPage.setRecords(records);
        return resultPage;
    }

    @Override
    public Page<Map<String, Object>> getReports(int pageNum, int pageSize, Integer status) {
        Page<PostReport> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PostReport> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(PostReport::getStatus, status);
        }
        wrapper.orderByAsc(PostReport::getStatus).orderByDesc(PostReport::getCreateTime);
        Page<PostReport> reportPage = postReportMapper.selectPage(page, wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (PostReport r : reportPage.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", r.getId());
            item.put("targetType", r.getTargetType());
            item.put("targetId", r.getTargetId());
            item.put("reporter", r.getReporter());
            item.put("reason", r.getReason());
            item.put("status", r.getStatus());
            item.put("handler", r.getHandler());
            item.put("handleTime", r.getHandleTime());
            item.put("createTime", r.getCreateTime());
            // 附带目标内容预览，方便管理员判断
            if (r.getTargetType() == 0) {
                Post post = postMapper.selectById(r.getTargetId());
                item.put("targetContent", post != null ? summary(post.getContent()) : "内容已删除");
                item.put("targetAuthor", post != null ? post.getUsername() : "-");
            } else {
                PostComment comment = postCommentMapper.selectById(r.getTargetId());
                item.put("targetContent", comment != null ? summary(comment.getContent()) : "内容已删除");
                item.put("targetAuthor", comment != null ? comment.getUsername() : "-");
            }
            records.add(item);
        }
        Page<Map<String, Object>> resultPage = new Page<>(pageNum, pageSize, reportPage.getTotal());
        resultPage.setRecords(records);
        return resultPage;
    }

    @Override
    public long countPendingReports() {
        LambdaQueryWrapper<PostReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostReport::getStatus, 0);
        Long count = postReportMapper.selectCount(wrapper);
        return count == null ? 0 : count;
    }

    @Override
    @Transactional
    public void handleReport(Integer reportId, String action, String handler) {
        PostReport report = postReportMapper.selectById(reportId);
        if (report == null) {
            throw new IllegalArgumentException("举报记录不存在");
        }
        if (report.getStatus() != null && report.getStatus() == 1) {
            throw new IllegalArgumentException("该举报已处理，请勿重复操作");
        }
        if (!"delete".equals(action) && !"ignore".equals(action)) {
            throw new IllegalArgumentException("处理动作不合法（delete/ignore）");
        }

        if ("delete".equals(action)) {
            // 删除被举报的内容（内容可能已被删除，忽略不存在的情况）
            try {
                if (report.getTargetType() == 0) {
                    deletePost(report.getTargetId(), handler, true);
                } else {
                    deleteComment(report.getTargetId(), handler, true);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        // 同一目标的所有待处理举报一并标记为已处理（deletePost/deleteComment 可能已清理掉这些记录）
        LambdaQueryWrapper<PostReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostReport::getTargetType, report.getTargetType())
                .eq(PostReport::getTargetId, report.getTargetId())
                .eq(PostReport::getStatus, 0);
        List<PostReport> pendings = postReportMapper.selectList(wrapper);
        for (PostReport r : pendings) {
            r.setStatus(1);
            r.setHandler(handler);
            r.setHandleTime(LocalDateTime.now());
            postReportMapper.updateById(r);
        }
    }

    private String summary(String content) {
        if (content == null) return "";
        return content.length() > 50 ? content.substring(0, 50) + "..." : content;
    }
}
