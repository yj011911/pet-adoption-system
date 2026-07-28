package com.example.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.Result;
import com.example.service.AnnouncementService;
import com.example.service.OperationLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import com.example.model.Announcement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/announcements")
@Tag(name = "系统公告模块", description = "公告的发布与管理")
public class AnnouncementController {

    @Autowired
    private AnnouncementService announcementService;

    @Autowired
    private OperationLogService operationLogService;

    // ========================== 管理员接口 ==========================

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "创建公告（管理员）")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "创建成功，返回公告对象",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Announcement.class)))
    })
    public Result<Announcement> createAnnouncement(@RequestBody Announcement announcement, HttpServletRequest request) {
        String operator = (String) request.getAttribute("username");
        announcement.setCreator(operator);
        Announcement created = announcementService.createAnnouncement(announcement);
        operationLogService.log(operator, "CREATE_ANNOUNCEMENT", "创建公告：" + announcement.getTitle());
        return Result.success(created);
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新公告（管理员）")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "更新成功")
    })
    public Result<Void> updateAnnouncement(@RequestBody Announcement announcement, HttpServletRequest request) {
        String operator = (String) request.getAttribute("username");
        announcementService.updateAnnouncement(announcement);
        operationLogService.log(operator, "UPDATE_ANNOUNCEMENT", "更新公告 ID=" + announcement.getId());
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除公告（管理员）")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "删除成功")
    })
    public Result<Void> deleteAnnouncement(@Parameter(description = "公告 ID", example = "1") @PathVariable Integer id, HttpServletRequest request) {
        String operator = (String) request.getAttribute("username");
        announcementService.deleteAnnouncement(id);
        operationLogService.log(operator, "DELETE_ANNOUNCEMENT", "删除公告 ID=" + id);
        return Result.success();
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "分页查询所有公告（管理员）")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回分页公告列表")
    })
    public Result<Page<Announcement>> getAllAnnouncements(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "15") @RequestParam(defaultValue = "15") int pageSize,
            @Parameter(description = "关键词（全文搜索标题/内容）") @RequestParam(required = false) String keyword) {
        return Result.success(announcementService.getAllAnnouncements(pageNum, pageSize, keyword));
    }

    // ========================== 公开接口 ==========================

    @GetMapping("/published")
    @Operation(summary = "获取已发布的公告")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回已发布的公告列表")
    })
    public Result<List<Announcement>> getPublishedAnnouncements() {
        return Result.success(announcementService.getPublishedAnnouncements());
    }
}
