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
@TableName("announcements")
@Schema(description = "系统公告")
public class Announcement {
    @TableId(type = IdType.AUTO)
    @Schema(description = "公告 ID", example = "1")
    private Integer id;

    @Schema(description = "公告标题", example = "欢迎来到宠物管理系统")
    private String title;

    @Schema(description = "公告内容")
    private String content;

    @Schema(description = "创建者用户名", example = "admin")
    private String creator;

    @Schema(description = "状态：0-草稿，1-已发布", example = "1")
    private Integer status;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "创建时间", example = "2026-01-01T12:00:00")
    private LocalDateTime createTime;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "更新时间", example = "2026-01-01T12:00:00")
    private LocalDateTime updateTime;
}
