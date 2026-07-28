package com.example.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.Result;
import com.example.mapper.NotificationMapper;
import com.example.model.Notification;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@Tag(name = "站内通知", description = "通知列表、标记已读")
public class NotificationController {

    @Autowired
    private NotificationMapper notificationMapper;

    @GetMapping
    @Operation(summary = "查询我的最近通知（最多 50 条）")
    public Result<List<Notification>> myNotifications(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUsername, username)
               .orderByDesc(Notification::getCreateTime)
               .last("LIMIT 50");
        return Result.success(notificationMapper.selectList(wrapper));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "标记单条通知为已读")
    public Result<String> markRead(@Parameter(description = "通知 ID", example = "1") @PathVariable Integer id,
                                   HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        LambdaUpdateWrapper<Notification> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Notification::getId, id)
               .eq(Notification::getUsername, username)
               .set(Notification::getIsRead, 1);
        notificationMapper.update(null, wrapper);
        return Result.success("已读");
    }

    @PutMapping("/read-all")
    @Operation(summary = "标记我的全部通知为已读")
    public Result<String> markAllRead(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        LambdaUpdateWrapper<Notification> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Notification::getUsername, username)
               .eq(Notification::getIsRead, 0)
               .set(Notification::getIsRead, 1);
        notificationMapper.update(null, wrapper);
        return Result.success("全部已读");
    }
}
