package com.example.examsystembackend.exam.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ExamPaperQuestionVO {

    private Long recordQuestionId;

    private Long questionId;

    private String questionType;

    private String questionTitle;

    private BigDecimal questionScore;

    private String studentAnswer;

    private Integer sortNo;

    private List<ExamPaperOptionVO> options;
}
