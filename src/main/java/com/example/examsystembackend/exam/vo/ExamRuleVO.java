package com.example.examsystembackend.exam.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamRuleVO {

    private Long id;

    private Long examId;

    private String questionType;

    private Integer questionCount;

    private BigDecimal scorePerQuestion;

    private String difficulty;
}
