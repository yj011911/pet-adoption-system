package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.AnnouncementMapper;
import com.example.mapper.UserMapper;
import com.example.model.Announcement;
import com.example.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    @Autowired
    private AnnouncementMapper announcementMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private EmailService emailService;

    @Autowired
    private NotificationService notificationService;

    /** 全文搜索开关：true 时用 MySQL ngram 全文索引，关闭或关键词过短时回退 LIKE */
    @org.springframework.beans.factory.annotation.Value("${app.search.fulltext:false}")
    private boolean fulltextEnabled;

    @Override
    @CacheEvict(value = "publishedAnnouncements", allEntries = true)
    public Announcement createAnnouncement(Announcement announcement) {
        LocalDateTime now = LocalDateTime.now();
        announcement.setCreateTime(now);
        announcement.setUpdateTime(now);
        if (announcement.getStatus() == null) {
            announcement.setStatus(1); // 默认发布
        }
        announcementMapper.insert(announcement);

        // 如果公告状态为"已发布"，通知所有用户
        if (announcement.getStatus() == 1) {
            sendAnnouncementNotification(announcement);
        }

        return announcement;
    }

    private void sendAnnouncementNotification(Announcement announcement) {
        // 站内 WebSocket 广播（所有在线用户铃铛实时弹出）
        try {
            notificationService.notifyAnnouncement(announcement.getTitle(), announcement.getId());
        } catch (Exception e) {
            // 通知失败不影响公告发布
        }
        try {
            List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>().isNotNull(User::getEmail).ne(User::getEmail, "")
            );
            for (User user : users) {
                emailService.sendHtmlMail(user.getEmail(),
                    "📢 " + announcement.getTitle(),
                    emailService.buildAnnouncementEmail(
                        user.getUsername(), announcement.getTitle(), announcement.getContent()));
            }
        } catch (Exception e) {
            // 邮件发送失败不影响公告发布
        }
    }

    @Override
    @CacheEvict(value = "publishedAnnouncements", allEntries = true)
    public void updateAnnouncement(Announcement announcement) {
        // 取旧状态：草稿→发布时同样触发通知
        Announcement old = announcementMapper.selectById(announcement.getId());
        announcement.setUpdateTime(LocalDateTime.now());
        int rows = announcementMapper.updateById(announcement);
        if (rows == 0) {
            throw new IllegalArgumentException("公告不存在，ID：" + announcement.getId());
        }
        if (old != null && (old.getStatus() == null || old.getStatus() != 1)
                && announcement.getStatus() != null && announcement.getStatus() == 1) {
            sendAnnouncementNotification(announcement);
        }
    }

    @Override
    @CacheEvict(value = "publishedAnnouncements", allEntries = true)
    public void deleteAnnouncement(Integer id) {
        announcementMapper.deleteById(id);
    }

    @Override
    public Page<Announcement> getAllAnnouncements(int pageNum, int pageSize, String keyword) {
        Page<Announcement> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            // 标题+内容走 MATCH 全文索引（ngram 分词，最小 2 字），否则回退 LIKE
            if (fulltextEnabled && kw.codePointCount(0, kw.length()) >= 2) {
                wrapper.apply("MATCH(title, content) AGAINST({0})", kw);
            } else {
                wrapper.and(w -> w.like(Announcement::getTitle, kw).or().like(Announcement::getContent, kw));
            }
        }
        wrapper.orderByDesc(Announcement::getCreateTime);
        return announcementMapper.selectPage(page, wrapper);
    }

    @Override
    @Cacheable(value = "publishedAnnouncements", unless = "#result.isEmpty()")
    public List<Announcement> getPublishedAnnouncements() {
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Announcement::getStatus, 1)
               .orderByDesc(Announcement::getCreateTime);
        return announcementMapper.selectList(wrapper);
    }
}
