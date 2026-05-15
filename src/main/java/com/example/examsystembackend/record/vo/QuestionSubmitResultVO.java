package com.example.examsystembackend.record.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class QuestionSubmitResultVO {

    private Long recordQuestionId;

    private Long questionId;

    private String questionType;

    private BigDecimal questionScore;

    private String studentAnswer;

    private Integer isCorrect;

    private BigDecimal actualScore;
}
