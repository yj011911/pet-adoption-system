package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("users")
@Schema(description = "用户信息")
public class User {
    @TableId(type = IdType.AUTO)
    @Schema(description = "用户 ID", example = "1")
    private Integer id;

    @Schema(description = "用户名", example = "admin")
    private String username;

    @Schema(description = "密码（BCrypt 加密，列表中不返回）", hidden = true)
    private String password;

    @Schema(description = "角色：0-普通用户，1-管理员", example = "0")
    private Integer role;

    @Schema(description = "状态：0-正常，1-禁用", example = "0")
    private Integer status;

    @Schema(description = "创建时间", example = "2026-01-01T12:00:00")
    private LocalDateTime createTime;

    // ===== 个人中心扩展字段 =====
    @Schema(description = "昵称", example = "小明")
    private String nickname;

    @Schema(description = "头像路径", example = "/images/avatar.jpg")
    private String avatar;

    @Schema(description = "手机号", example = "13800138000")
    private String phone;

    @Schema(description = "邮箱", example = "user@example.com")
    private String email;

    @Schema(description = "个人简介", example = "热爱小动物的人")
    private String bio;
}
