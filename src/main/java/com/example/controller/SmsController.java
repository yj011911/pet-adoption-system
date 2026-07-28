package com.example.controller;

import com.example.Result;
import com.example.service.SmsService;
import com.example.service.SmsService.Scene;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 短信验证码接口：
 * - POST /sms/send   发送验证码到手机（支持多场景）
 * - POST /sms/verify 验证输入的验证码（支持多场景）
 *
 * scene 取值：login / change_phone / reset_password / bind_phone / verify_phone
 */
@RestController
@RequestMapping("/sms")
@Tag(name = "短信验证", description = "短信验证码发送与校验，支持多种业务场景")
public class SmsController {

    @Autowired
    private SmsService smsService;

    @PostMapping("/send")
    @Operation(summary = "发送短信验证码",
            description = "按场景发送验证码。scene 可选值：login（登录/注册）、change_phone（修改绑定手机）、reset_password（重置密码）、bind_phone（绑定新手机）、verify_phone（验证已绑定手机）。不传 scene 默认为 login。")
    public Result<String> sendCode(@RequestBody Map<String, String> data) {
        String phone = data.get("phone");
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error("请输入有效的手机号");
        }

        Scene scene = parseScene(data.get("scene"));

        return switch (smsService.sendVerificationCode(phone, scene)) {
            case SUCCESS -> Result.success("验证码已发送");
            case COOLDOWN -> Result.error("发送过于频繁，请稍后再试");
            case FAILED -> Result.error("短信发送失败，请稍后重试或联系管理员");
        };
    }

    @PostMapping("/verify")
    @Operation(summary = "验证短信验证码",
            description = "按场景校验验证码。scene 需与发送时一致，不传默认为 login。")
    public Result<String> verifyCode(@RequestBody Map<String, String> data) {
        String phone = data.get("phone");
        String code = data.get("code");

        if (phone == null || code == null) {
            return Result.error("手机号和验证码不能为空");
        }

        Scene scene = parseScene(data.get("scene"));

        boolean valid = smsService.verifyCode(phone, code, scene);
        if (valid) {
            return Result.success("验证成功");
        } else {
            return Result.error("验证码错误或已过期");
        }
    }

    // ==================== 工具方法 ====================

    private Scene parseScene(String sceneStr) {
        if (sceneStr == null || sceneStr.isEmpty()) {
            return Scene.LOGIN;
        }
        try {
            // 将前端传来的 key（如 change_phone）映射到枚举
            for (Scene s : Scene.values()) {
                if (s.getKey().equalsIgnoreCase(sceneStr)) {
                    return s;
                }
            }
        } catch (Exception ignored) {
        }
        return Scene.LOGIN;
    }
}
