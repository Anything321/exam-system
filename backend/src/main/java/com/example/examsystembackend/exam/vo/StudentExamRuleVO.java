package com.example.examsystembackend.exam.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class StudentExamRuleVO {

    private String questionType;

    private Integer questionCount;

    private BigDecimal scorePerQuestion;

    private String difficulty;
}
