package com.example.examsystembackend.record.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class AdminExamRecordQuestionVO {

    private Long recordQuestionId;

    private Long questionId;

    private String questionType;

    private String questionTitle;

    private BigDecimal questionScore;

    private String studentAnswer;

    private String standardAnswer;

    private Integer isCorrect;

    private BigDecimal actualScore;

    private Integer sortNo;

    private String analysis;

    private List<AdminExamRecordOptionVO> options;
}
