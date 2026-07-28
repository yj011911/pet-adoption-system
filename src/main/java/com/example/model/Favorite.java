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
@TableName("favorites")
@Schema(description = "收藏记录")
public class Favorite {
    @TableId(type = IdType.AUTO)
    @Schema(description = "收藏 ID", example = "1")
    private Integer id;

    @Schema(description = "收藏者用户名", example = "user1")
    private String username;

    @Schema(description = "收藏的宠物 ID", example = "3")
    private Integer petId;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "收藏时间", example = "2026-06-01T14:30:00")
    private LocalDateTime createTime;
}
