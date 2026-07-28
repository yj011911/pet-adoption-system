package com.example.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.Result;
import com.example.model.Appointment;
import com.example.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@Tag(name = "看宠预约", description = "到店看宠预约：用户发起/取消，管理员确认/拒绝")
@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    //========================== 管理端接口（必须放在前面） ==========================

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "分页查询所有预约（管理员，可按状态筛选）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回分页预约列表（含宠物信息）"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Page<Map<String, Object>>> getAdminAppointments(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "15") @RequestParam(defaultValue = "15") int pageSize,
            @Parameter(description = "状态: 0-待确认 1-已确认 2-已拒绝 3-已取消，不传为全部") @RequestParam(required = false) Integer status) {
        return Result.success(appointmentService.getAdminAppointments(pageNum, pageSize, status));
    }

    @GetMapping("/admin/pending-count")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "待确认预约数量（管理端角标）")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回待确认预约数量"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Long> getPendingCount() {
        return Result.success(appointmentService.countPending());
    }

    @PutMapping("/admin/{id}/review")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "处理预约（管理员）：1-确认 2-拒绝")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "处理成功"),
        @ApiResponse(responseCode = "400", description = "预约不存在或已处理"),
        @ApiResponse(responseCode = "403", description = "权限不足")
    })
    public Result<Appointment> reviewAppointment(
            @Parameter(description = "预约 ID", example = "1") @PathVariable Integer id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        String reviewer = (String) request.getAttribute("username");
        Integer status = body.get("status") != null ? Integer.valueOf(body.get("status").toString()) : null;
        String comment = body.get("comment") != null ? body.get("comment").toString() : null;
        return Result.success(appointmentService.reviewAppointment(id, status, reviewer, comment));
    }

    //========================== 用户端接口 ==========================

    @PostMapping
    @Operation(summary = "发起看宠预约")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "预约成功，等待管理员确认"),
        @ApiResponse(responseCode = "400", description = "宠物不存在/日期不合法/重复预约"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期")
    })
    public Result<Appointment> createAppointment(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Integer petId = body.get("petId") != null ? Integer.valueOf(body.get("petId").toString()) : null;
        if (petId == null) {
            throw new IllegalArgumentException("宠物 ID 不能为空！");
        }
        LocalDate visitDate;
        try {
            visitDate = body.get("visitDate") != null ? LocalDate.parse(body.get("visitDate").toString()) : null;
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("预约日期格式不正确，应为 yyyy-MM-dd！");
        }
        String timeSlot = body.get("timeSlot") != null ? body.get("timeSlot").toString() : null;
        String phone = body.get("phone") != null ? body.get("phone").toString() : null;
        String remark = body.get("remark") != null ? body.get("remark").toString() : null;
        return Result.success(appointmentService.createAppointment(username, petId, visitDate, timeSlot, phone, remark));
    }

    @GetMapping("/my")
    @Operation(summary = "查询我的预约列表")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "返回我的预约列表（含宠物信息）"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期")
    })
    public Result<List<Map<String, Object>>> getMyAppointments(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(appointmentService.getMyAppointments(username));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "取消我的预约")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "取消成功"),
        @ApiResponse(responseCode = "400", description = "预约不存在/非本人/已处理"),
        @ApiResponse(responseCode = "401", description = "未登录或 Token 过期")
    })
    public Result<Appointment> cancelAppointment(
            @Parameter(description = "预约 ID", example = "1") @PathVariable Integer id,
            HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        return Result.success(appointmentService.cancelAppointment(id, username));
    }
}
