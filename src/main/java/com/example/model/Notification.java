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
@TableName("notifications")
@Schema(description = "站内通知")
public class Notification {
    @TableId(type = IdType.AUTO)
    @Schema(description = "通知 ID", example = "1")
    private Integer id;

    @Schema(description = "接收人用户名", example = "user1")
    private String username;

    @Schema(description = "通知类型", example = "PET_COMMENT")
    private String type;

    @Schema(description = "标题", example = "宠物收到新留言")
    private String title;

    @Schema(description = "内容", example = "用户 user2 在您领养的「旺财」下留言了")
    private String message;

    @Schema(description = "关联对象 ID（帖子/宠物/领养/公告）", example = "5")
    private Integer refId;

    @Schema(description = "是否已读：0-未读，1-已读", example = "0")
    private Integer isRead;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "创建时间", example = "2026-07-25T10:00:00")
    private LocalDateTime createTime;
}
