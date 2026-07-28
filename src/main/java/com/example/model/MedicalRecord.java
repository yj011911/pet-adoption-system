package com.example.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("medical_records")
public class MedicalRecord {
    @TableId(type = IdType.AUTO)
    private Integer id;

    // petId 由 URL 路径注入（Controller 中 setPetId），不参与 @Valid 校验
    private Integer petId;

    @NotNull(message = "就诊日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate visitDate;

    @NotBlank(message = "症状描述不能为空")
    private String symptoms;

    private String diagnosis;
    private String prescription;
    private String treatment;
    private BigDecimal cost;
    private String hospital;
    private String veterinarian;
    private String attachments;
    private String notes;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
