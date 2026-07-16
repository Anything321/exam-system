package com.example.examsystembackend.record.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExamResultVO {

    private Long recordId;

    private Long examId;

    private String examName;

    private String status;

    private BigDecimal totalScore;

    private BigDecimal passScore;

    private Boolean passed;

    private LocalDateTime submitTime;

    private List<ExamResultQuestionVO> questionResults;

    private List<ExamResultQuestionVO> questions;
}
