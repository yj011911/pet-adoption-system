package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;

import java.time.LocalDateTime;

@Data
@TableName("login_records")
@Schema(description = "登录记录")
public class LoginRecord {
    @TableId(type = IdType.AUTO)
    @Schema(description = "记录 ID", example = "1")
    private Integer id;

    @Schema(description = "登录用户名", example = "user1")
    private String username;

    @Schema(description = "登录 IP", example = "192.168.1.100")
    private String ip;

    @Schema(description = "是否成功：0-失败，1-成功", example = "1")
    private Integer success;

    @Schema(description = "详情（失败原因等）", example = "登录成功")
    private String detail;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "登录时间", example = "2026-07-25T10:00:00")
    private LocalDateTime createTime;
}
