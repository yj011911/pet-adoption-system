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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("vaccinations")
public class Vaccination {
    @TableId(type = IdType.AUTO)
    private Integer id;

    // petId 由 URL 路径注入（Controller 中 setPetId），不参与 @Valid 校验
    private Integer petId;

    @NotBlank(message = "疫苗名称不能为空")
    private String vaccineName;

    private String vaccineBatch;

    @NotNull(message = "接种日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate vaccinateDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate nextDate;

    private String veterinarian;
    private String hospital;
    private String notes;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
