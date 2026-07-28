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
@TableName("operation_logs")
@Schema(description = "操作日志")
public class OperationLog {
    @TableId(type = IdType.AUTO)
    @Schema(description = "日志 ID", example = "1")
    private Integer id;

    @Schema(description = "操作人用户名", example = "admin")
    private String username;

    @Schema(description = "操作类型", example = "ADD_PET",
            allowableValues = {"ADD_PET", "EDIT_PET", "DELETE_PET", "BATCH_DELETE_PETS",
                    "REVIEW_ADOPTION", "BATCH_REVIEW_ADOPTIONS", "LOGIN", "LOGOUT",
                    "EXPORT_DATA", "RESET_PASSWORD", "RESTORE_PET", "PERMANENT_DELETE_PET",
                    "CREATE_ANNOUNCEMENT", "UPDATE_ANNOUNCEMENT", "DELETE_ANNOUNCEMENT"})
    private String action;

    @Schema(description = "操作详情", example = "添加宠物：旺财")
    private String detail;

    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @Schema(description = "创建时间", example = "2026-06-01T12:00:00")
    private LocalDateTime createTime;
}
