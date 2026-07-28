package com.example.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.security.JwtUtil;
import com.example.Result;
import com.example.mapper.LoginRecordMapper;
import com.example.model.LoginRecord;
import com.example.service.AuthService;
import com.example.service.JwtBlacklistService;
import com.example.service.LoginRateLimiter;
import com.example.service.OperationLogService;
import com.example.service.RefreshTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@Tag(name = "认证管理模块", description = "负责用户认证、注册和密码管理")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private OperationLogService operationLogService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    @Autowired
    private JwtBlacklistService jwtBlacklistService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private LoginRecordMapper loginRecordMapper;

    /**
     * 写入登录记录（异常不影响登录主流程）
     */
    private void recordLogin(String username, String ip, boolean success, String detail) {
        try {
            LoginRecord record = new LoginRecord();
            record.setUsername(username);
            record.setIp(ip);
            record.setSuccess(success ? 1 : 0);
            record.setDetail(detail);
            loginRecordMapper.insert(record);
        } catch (Exception e) {
            // 记录失败不影响登录
        }
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "通过用户名和密码登录系统，成功后返回 Access Token 和 Refresh Token。同一 IP 连续失败 5 次将被锁定 5 分钟。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "登录成功，返回双 Token",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Result.class))),
            @ApiResponse(responseCode = "500", description = "登录失败（用户名不存在 / 密码错误 / 账号被禁用 / 登录过于频繁）")
    })
    public Result<Map<String, String>> login(@RequestBody Map<String, String> loginData, HttpServletRequest request) {
        String username = loginData.get("username");
        String password = loginData.get("password");

        String clientIp = request.getRemoteAddr();
        String rateKey = clientIp + ":" + (username != null ? username : "");

        int remainingSeconds = loginRateLimiter.getRemainingLockSeconds(rateKey);
        if (remainingSeconds > 0) {
            return Result.error("登录尝试过于频繁，请 " + remainingSeconds + " 秒后再试");
        }

        try {
            String accessToken = authService.login(username, password);
            loginRateLimiter.clearRecord(rateKey);

            // 生成 refresh token 并存储到 Redis
            Integer role = jwtUtil.extractRole(accessToken);
            String refreshToken = jwtUtil.generateRefreshToken(username, role);
            refreshTokenService.save(username, refreshToken);

            operationLogService.log(username, "LOGIN", "用户 " + username + " 登录成功");
            recordLogin(username, clientIp, true, "登录成功");

            Map<String, String> tokens = new HashMap<>();
            tokens.put("accessToken", accessToken);
            tokens.put("refreshToken", refreshToken);
            return Result.success(tokens);
        } catch (IllegalArgumentException e) {
            int remaining = loginRateLimiter.recordFailure(rateKey);
            String msg = e.getMessage();
            if (remaining > 0) {
                msg += "（还剩 " + remaining + " 次尝试机会）";
            } else {
                msg += "（已锁定 5 分钟）";
            }
            recordLogin(username, clientIp, false, e.getMessage());
            return Result.error(msg);
        }
    }

    @GetMapping("/login-history")
    @Operation(summary = "查询最近登录记录", description = "需要登录。返回当前用户最近 20 条登录记录（含成功/失败、IP、时间）。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "返回登录记录列表")
    })
    public Result<List<LoginRecord>> loginHistory(HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        LambdaQueryWrapper<LoginRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LoginRecord::getUsername, username)
               .orderByDesc(LoginRecord::getCreateTime)
               .last("LIMIT 20");
        return Result.success(loginRecordMapper.selectList(wrapper));
    }

    @PostMapping("/refresh")
    @Operation(summary = "刷新 Access Token", description = "使用有效的 Refresh Token 获取新的 Access Token，同时轮转 Refresh Token。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "刷新成功，返回新的双 Token"),
            @ApiResponse(responseCode = "500", description = "Refresh Token 无效或已过期")
    })
    public Result<Map<String, String>> refresh(@RequestBody Map<String, String> data) {
        String refreshToken = data.get("refreshToken");
        if (refreshToken == null || refreshToken.isEmpty()) {
            return Result.error("Refresh Token 不能为空");
        }

        try {
            // 验证 refresh token 签名和有效期
            String username = jwtUtil.extractUsername(refreshToken);
            Integer role = jwtUtil.extractRole(refreshToken);

            // 验证 refresh token 与 Redis 中存储的一致
            if (!refreshTokenService.isValid(username, refreshToken)) {
                return Result.error("Refresh Token 已失效，请重新登录");
            }

            // 生成新的 access token
            String newAccessToken = jwtUtil.generateToken(username, role);

            // 轮转 refresh token（删旧存新）
            String newRefreshToken = jwtUtil.generateRefreshToken(username, role);
            refreshTokenService.save(username, newRefreshToken);

            Map<String, String> tokens = new HashMap<>();
            tokens.put("accessToken", newAccessToken);
            tokens.put("refreshToken", newRefreshToken);
            return Result.success(tokens);
        } catch (Exception e) {
            return Result.error("Refresh Token 无效或已过期，请重新登录");
        }
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "注册新用户。密码要求：至少 8 位，包含大小写字母和数字。用户名不超过 20 位。邮箱必填。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "注册成功"),
            @ApiResponse(responseCode = "500", description = "注册失败（用户名已存在 / 邮箱已注册 / 密码不符合要求 / 邮箱格式无效）")
    })
    public Result<String> register(@RequestBody Map<String, String> registerData) {
        String username = registerData.get("username");
        String password = registerData.get("password");
        String email = registerData.get("email");
        String phone = registerData.get("phone");

        try {
            authService.register(username, password, email, phone);
            return Result.success("注册成功");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/change-password")
    @Operation(summary = "用户修改密码", description = "需要登录状态。新密码不能与旧密码相同，需满足密码复杂度要求。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "密码修改成功"),
            @ApiResponse(responseCode = "500", description = "修改失败（旧密码不正确 / 新密码不符合要求 / 新旧密码相同）")
    })
    public Result<String> changePassword(@RequestBody Map<String, String> data, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        String oldPassword = data.get("oldPassword");
        String newPassword = data.get("newPassword");

        try {
            authService.changePassword(username, oldPassword, newPassword);
            return Result.success("密码修改成功");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/admin/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员重置用户密码", description = "管理员操作，将指定用户的密码重置为默认值 123456。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "密码重置成功，密码已重置为 123456"),
            @ApiResponse(responseCode = "403", description = "权限不足，仅管理员可访问"),
            @ApiResponse(responseCode = "500", description = "用户不存在")
    })
    public Result<String> adminResetPassword(@RequestBody Map<String, String> data, HttpServletRequest request) {
        String targetUsername = data.get("username");
        String operator = (String) request.getAttribute("username");

        try {
            authService.adminResetPassword(targetUsername);
            operationLogService.log(operator, "RESET_PASSWORD", "重置用户 " + targetUsername + " 的密码");
            return Result.success("已将 " + targetUsername + " 的密码重置为 123456");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "用户登出", description = "将当前 JWT Token 加入黑名单，并清除 Refresh Token，登出后不可再用。")
    public Result<String> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.error("未提供有效的 Token");
        }

        String token = authHeader.substring(7);
        String username = (String) request.getAttribute("username");

        // 计算剩余过期时间并加入黑名单
        long remaining = jwtUtil.getRemainingExpiration(token);
        jwtBlacklistService.addToBlacklist(token, remaining);

        // 清除 refresh token，阻止后续刷新
        if (username != null) {
            refreshTokenService.delete(username);
            operationLogService.log(username, "LOGOUT", "用户 " + username + " 登出");
        }

        return Result.success("已登出，Token 已失效");
    }

    // ==================== 短信验证码相关接口 ====================

    @PostMapping("/reset-password-sms")
    @Operation(summary = "通过短信验证码重置密码",
            description = "无需登录。用户输入注册时绑定的手机号，收到验证码后连同新密码一起提交，即可重置密码。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "密码重置成功"),
            @ApiResponse(responseCode = "500", description = "验证码错误 / 手机号未注册 / 新密码不符合要求")
    })
    public Result<String> resetPasswordBySms(@RequestBody Map<String, String> data) {
        String phone = data.get("phone");
        String smsCode = data.get("smsCode");
        String newPassword = data.get("newPassword");

        if (phone == null || smsCode == null || newPassword == null) {
            return Result.error("手机号、验证码和新密码不能为空");
        }

        try {
            authService.resetPasswordBySms(phone, smsCode, newPassword);
            return Result.success("密码重置成功，请使用新密码登录");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/change-phone")
    @Operation(summary = "修改绑定手机号",
            description = "需要登录。先向旧手机发送 scene=change_phone 的验证码，验证通过后将手机号更新为新手机号。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "手机号修改成功"),
            @ApiResponse(responseCode = "500", description = "验证码错误 / 新手机号已被绑定 / 当前未绑定手机")
    })
    public Result<String> changePhone(@RequestBody Map<String, String> data, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        String smsCode = data.get("smsCode");
        String newPhone = data.get("newPhone");

        if (smsCode == null || newPhone == null) {
            return Result.error("验证码和新手机号不能为空");
        }

        try {
            authService.changePhone(username, smsCode, newPhone);
            return Result.success("手机号修改成功");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/bind-phone")
    @Operation(summary = "绑定新手机号",
            description = "需要登录，且用户当前未绑定手机号。先向新手机发送 scene=bind_phone 的验证码，验证通过后绑定。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "手机号绑定成功"),
            @ApiResponse(responseCode = "500", description = "验证码错误 / 手机号已被绑定 / 已绑定过手机")
    })
    public Result<String> bindPhone(@RequestBody Map<String, String> data, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        String phone = data.get("phone");
        String smsCode = data.get("smsCode");

        if (phone == null || smsCode == null) {
            return Result.error("手机号和验证码不能为空");
        }

        try {
            authService.bindPhone(username, phone, smsCode);
            return Result.success("手机号绑定成功");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/verify-phone")
    @Operation(summary = "验证当前绑定的手机号",
            description = "需要登录。先向当前绑定手机发送 scene=verify_phone 的验证码，验证通过后返回成功。可用于敏感操作前的二次验证。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "手机号验证成功"),
            @ApiResponse(responseCode = "500", description = "验证码错误 / 当前未绑定手机")
    })
    public Result<String> verifyPhone(@RequestBody Map<String, String> data, HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        String smsCode = data.get("smsCode");

        if (smsCode == null) {
            return Result.error("验证码不能为空");
        }

        try {
            authService.verifyPhone(username, smsCode);
            return Result.success("手机号验证成功");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }
}
