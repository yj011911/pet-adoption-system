package com.example.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.Result;
import com.example.mapper.UserMapper;
import com.example.service.OperationLogService;
import com.example.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import com.example.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/users")
@Tag(name = "用户管理模块")
public class UsersController {

    @Autowired
    private UserService userService;

    @Autowired
    private OperationLogService operationLogService;

    @Autowired
    private UserMapper userMapper;

    @GetMapping("/admin/list")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "分页获取用户列表")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回分页用户列表",
                    content = @Content(schema = @Schema(implementation = Result.class)))
    })
    public Result<Page<User>> listUsers(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数", example = "15") @RequestParam(defaultValue = "15") int pageSize) {
        Page<User> page = userService.getAllUsers(pageNum, pageSize);
        return Result.success(page);
    }

    @PutMapping("/admin/{username}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "设置用户状态（启用/禁用）")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "用户状态已更新",
                    content = @Content(schema = @Schema(implementation = Result.class))),
            @ApiResponse(responseCode = "500", description = "status 参数无效 / 不能禁用管理员")
    })
    public Result<Void> setUserStatus(
            @Parameter(description = "目标用户名", example = "user1") @PathVariable String username,
            @RequestBody Map<String, Integer> body,
            HttpServletRequest request) {
        Integer status = body.get("status");
        if (status == null || (status != 0 && status != 1)) {
            return Result.error("status 参数无效，必须为 0 或 1");
        }

        userService.setUserStatus(username, status);

        String operator = (String) request.getAttribute("username");
        String action = (status == 1) ? "禁用用户" : "启用用户";
        operationLogService.log(operator, action, "操作对象：" + username);

        return Result.success();
    }

    @DeleteMapping("/admin/{username}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除用户")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "删除成功",
                    content = @Content(schema = @Schema(implementation = Result.class))),
            @ApiResponse(responseCode = "500", description = "不能删除自己的账号 / 不能删除管理员")
    })
    public Result<Void> deleteUser(
            @Parameter(description = "要删除的用户名", example = "user1") @PathVariable String username,
            HttpServletRequest request) {
        String currentUsername = (String) request.getAttribute("username");

        // 不能删除自己
        if (currentUsername != null && currentUsername.equals(username)) {
            return Result.error("不能删除自己的账号");
        }

        userService.deleteUser(username);

        String operator = currentUsername;
        operationLogService.log(operator, "删除用户", "删除了用户：" + username);

        return Result.success();
    }

    @GetMapping("/admin/{username}/adoptions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "查看用户的领养记录")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回用户的领养记录列表",
                    content = @Content(schema = @Schema(implementation = Result.class)))
    })
    public Result<List<Map<String, Object>>> getUserAdoptions(
            @Parameter(description = "目标用户名", example = "user1") @PathVariable String username) {
        List<Map<String, Object>> adoptions = userService.getUserAdoptions(username);
        return Result.success(adoptions);
    }

    @GetMapping("/admin/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "获取用户统计数据")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回 totalUsers / activeUsers / disabledUsers 统计",
                    content = @Content(schema = @Schema(implementation = Result.class)))
    })
    public Result<Map<String, Object>> getUserStats() {
        long totalUsers = userService.countUsers();

        LambdaQueryWrapper<User> activeWrapper = new LambdaQueryWrapper<>();
        activeWrapper.eq(User::getStatus, 0).or().isNull(User::getStatus);
        long activeUsers = userMapper.selectCount(activeWrapper);

        LambdaQueryWrapper<User> disabledWrapper = new LambdaQueryWrapper<>();
        disabledWrapper.eq(User::getStatus, 1);
        long disabledUsers = userMapper.selectCount(disabledWrapper);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", totalUsers);
        stats.put("activeUsers", activeUsers);
        stats.put("disabledUsers", disabledUsers);

        return Result.success(stats);
    }
}
