package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("pets")
@Schema(description = "宠物信息")
public class Pet {
    @TableId(type = IdType.AUTO)
    @Schema(description = "宠物 ID", example = "1")
    private Integer id;

    @NotBlank(message = "名字不能为空")
    @Schema(description = "宠物名字", example = "旺财")
    private String name;

    @Schema(description = "健康状态: 优秀/良好/一般/较差", example = "良好")
    private String healthStatus;

    @Min(value = 0, message = "年龄不能小于0")
    @Schema(description = "年龄（岁）", example = "2")
    private int age;

    @Schema(description = "性别：公/母/未知", example = "公")
    private String gender;

    @Schema(description = "宠物种类", example = "狗")
    private String species;

    @Schema(description = "宠物图片路径", example = "/images/pet.jpg")
    private String image;

    @Schema(description = "领养状态：0-可领养 1-申请中 2-已领养", example = "0")
    private Integer petAdoptionStatus;

    @TableLogic(value = "0", delval = "1")
    @Schema(description = "逻辑删除标记：0-未删除，1-已删除", example = "0")
    private Integer deleted;
}
