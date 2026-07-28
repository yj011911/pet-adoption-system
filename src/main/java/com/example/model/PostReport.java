package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("post_reports")
@Schema(description = "帖子/评论举报")
public class PostReport {
    @TableId(type = IdType.AUTO)
    @Schema(description = "举报 ID", example = "1")
    private Integer id;

    @Schema(description = "举报目标类型: 0-帖子, 1-评论", example = "0")
    private Integer targetType;

    @Schema(description = "目标 ID（帖子ID或评论ID）", example = "3")
    private Integer targetId;

    @Schema(description = "举报人用户名", example = "user1")
    private String reporter;

    @Schema(description = "举报原因", example = "含有不当言论")
    private String reason;

    @Schema(description = "处理状态: 0-待处理, 1-已处理", example = "0")
    private Integer status;

    @Schema(description = "处理人用户名", example = "admin")
    private String handler;

    @Schema(description = "处理时间", example = "2026-07-25T12:00:00")
    private LocalDateTime handleTime;

    @Schema(description = "举报时间", example = "2026-07-25T12:00:00")
    private LocalDateTime createTime;
}
