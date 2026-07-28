package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("pet_comments")
@Schema(description = "宠物评论")
public class PetComment {
    @TableId(type = IdType.AUTO)
    @Schema(description = "评论 ID", example = "1")
    private Integer id;

    @Schema(description = "所属宠物 ID", example = "3")
    private Integer petId;

    @Schema(description = "评论者用户名", example = "user1")
    private String username;

    @Schema(description = "评论内容", example = "好可爱的猫咪！")
    private String content;

    @Schema(description = "评论时间", example = "2026-06-01T15:00:00")
    private LocalDateTime createTime;
}
