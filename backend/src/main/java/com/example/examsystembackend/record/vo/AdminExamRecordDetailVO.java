package com.example.examsystembackend.record.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AdminExamRecordDetailVO {

    private Long recordId;

    private Long examId;

    private String examName;

    private Long studentId;

    private String studentUsername;

    private String studentRealName;

    private String status;

    private BigDecimal totalScore;

    private BigDecimal passScore;

    private Boolean passed;

    private LocalDateTime startTime;

    private LocalDateTime submitTime;

    private List<AdminExamRecordQuestionVO> questionResults;

    private List<AdminExamRecordQuestionVO> questions;
}
