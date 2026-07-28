package com.example.controller;

import com.example.Result;
import com.example.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/stats")
@Tag(name = "数据统计模块", description = "管理后台数据大屏聚合统计")
public class StatsController {

    @Autowired
    private StatsService statsService;

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "数据大屏聚合统计（管理员）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回指标卡、近30天趋势、分布及排行榜数据"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Map<String, Object>> getDashboard() {
        return Result.success(statsService.getDashboard());
    }
}
