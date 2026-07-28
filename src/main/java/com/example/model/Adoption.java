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
@TableName("adoptions")
@Schema(description = "领养申请记录")
public class Adoption {
    @TableId(type = IdType.AUTO)
    @Schema(description = "申请 ID", example = "1")
    private Integer id;

    @Schema(description = "宠物 ID", example = "3")
    private Integer petId;

    @Schema(description = "申请人用户名", example = "user1")
    private String applicantUsername;

    @Schema(description = "申请状态：0-待审核，1-审核通过，2-审核未通过，3-已取消", example = "0")
    private Integer status;

    @Schema(description = "申请留言（可选）", example = "家里有院子，有养狗经验")
    private String applyReason;

    @Schema(description = "审核人用户名", example = "admin")
    private String reviewer;

    @Schema(description = "审核意见", example = "条件符合，同意领养")
    private String reviewComment;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "审核时间", example = "2026-06-02T15:00:00")
    private LocalDateTime reviewTime;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "创建时间", example = "2026-06-01T10:30:00")
    private LocalDateTime createTime;
}
