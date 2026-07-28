package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 到店看宠预约记录
 * 状态机：0-待确认 → 1-已确认 / 2-已拒绝；0/1 可被用户取消为 3-已取消
 */
@Data
@TableName("appointments")
@Schema(description = "看宠预约记录")
public class Appointment {
    @TableId(type = IdType.AUTO)
    @Schema(description = "预约 ID", example = "1")
    private Integer id;

    @Schema(description = "宠物 ID", example = "3")
    private Integer petId;

    @Schema(description = "预约人用户名", example = "user1")
    private String username;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "预约到店日期", example = "2026-08-01")
    private LocalDate visitDate;

    @Schema(description = "时间段：上午/下午/晚上", example = "上午 10:00-12:00")
    private String timeSlot;

    @Schema(description = "联系电话", example = "13800138000")
    private String phone;

    @Schema(description = "备注留言（可选）", example = "想带家人一起来看看")
    private String remark;

    @Schema(description = "状态：0-待确认 1-已确认 2-已拒绝 3-已取消", example = "0")
    private Integer status;

    @Schema(description = "处理人用户名", example = "admin")
    private String reviewer;

    @Schema(description = "处理意见", example = "欢迎到店")
    private String reviewComment;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "处理时间", example = "2026-07-25 15:00:00")
    private LocalDateTime reviewTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间", example = "2026-07-25 10:30:00")
    private LocalDateTime createTime;
}
