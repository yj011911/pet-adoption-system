package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("posts")
@Schema(description = "社区帖子")
public class Post {
    @TableId(type = IdType.AUTO)
    @Schema(description = "帖子 ID", example = "1")
    private Integer id;

    @Schema(description = "作者用户名", example = "user1")
    private String username;

    @Schema(description = "帖子类型: 0-日常分享, 1-求助", example = "0")
    private Integer type;

    @Schema(description = "帖子正文", example = "今天带狗狗去公园玩啦！")
    private String content;

    @Schema(description = "图片URL列表，逗号分隔，最多9张", example = "/images/a.jpg,/images/b.jpg")
    private String images;

    @Schema(description = "点赞数", example = "12")
    private Integer likeCount;

    @Schema(description = "评论数", example = "3")
    private Integer commentCount;

    @Schema(description = "发布时间", example = "2026-07-25T12:00:00")
    private LocalDateTime createTime;
}
