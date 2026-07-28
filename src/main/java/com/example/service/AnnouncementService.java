package com.example.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.model.Announcement;
import java.util.List;

public interface AnnouncementService {
    // 管理员：创建公告
    Announcement createAnnouncement(Announcement announcement);

    // 管理员：更新公告
    void updateAnnouncement(Announcement announcement);

    // 管理员：删除公告
    void deleteAnnouncement(Integer id);

    // 管理员：分页查询所有公告（含草稿）
    default Page<Announcement> getAllAnnouncements(int pageNum, int pageSize) {
        return getAllAnnouncements(pageNum, pageSize, null);
    }

    // 管理员：分页查询所有公告（可附关键词全文搜索标题/内容）
    Page<Announcement> getAllAnnouncements(int pageNum, int pageSize, String keyword);

    // 用户/管理员：查询已发布的公告（最新在前）
    List<Announcement> getPublishedAnnouncements();
}
