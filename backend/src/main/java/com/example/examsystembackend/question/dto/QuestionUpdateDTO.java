package com.example.examsystembackend.question.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class QuestionUpdateDTO {

    @NotBlank(message = "题干不能为空")
    private String title;

    @NotBlank(message = "题型不能为空")
    private String questionType;

    @NotBlank(message = "难度不能为空")
    private String difficulty;

    @NotNull(message = "分值不能为空")
    @DecimalMin(value = "0.01", message = "分值必须大于0")
    private BigDecimal score;

    @NotBlank(message = "标准答案不能为空")
    private String answer;

    private String analysis;

    @NotNull(message = "状态不能为空")
    private Integer status;

    @Valid
    private List<QuestionOptionDTO> options;
}
