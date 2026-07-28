package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pet_images")
@Schema(description = "宠物图片")
public class PetImage {
    @TableId(type = IdType.AUTO)
    @Schema(description = "图片 ID", example = "1")
    private Integer id;

    @Schema(description = "所属宠物 ID", example = "1")
    private Integer petId;

    @Schema(description = "图片 URL", example = "/images/abc123.jpg")
    private String imageUrl;

    @Schema(description = "排序序号，越小越靠前", example = "0")
    private Integer sortOrder;

    @Schema(description = "创建时间", example = "2026-06-01T12:00:00")
    private LocalDateTime createTime;
}
