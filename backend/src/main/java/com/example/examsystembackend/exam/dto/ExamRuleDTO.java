package com.example.examsystembackend.exam.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamRuleDTO {

    @NotBlank(message = "题型不能为空")
    private String questionType;

    @NotNull(message = "抽题数量不能为空")
    @Min(value = 1, message = "抽题数量必须大于0")
    private Integer questionCount;

    @NotNull(message = "每题分数不能为空")
    @DecimalMin(value = "0.01", message = "每题分数必须大于0")
    private BigDecimal scorePerQuestion;

    private String difficulty;
}
