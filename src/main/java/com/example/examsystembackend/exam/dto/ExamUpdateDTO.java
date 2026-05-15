package com.example.examsystembackend.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExamUpdateDTO {

    @NotBlank(message = "考试名称不能为空")
    private String examName;

    private String description;

    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;

    @NotNull(message = "考试时长不能为空")
    @Min(value = 1, message = "考试时长必须大于0")
    private Integer durationMinutes;

    @NotNull(message = "及格分不能为空")
    @DecimalMin(value = "0.00", message = "及格分不能小于0")
    private BigDecimal passScore;

    @Valid
    @NotEmpty(message = "抽题规则不能为空")
    private List<ExamRuleDTO> rules;
}
