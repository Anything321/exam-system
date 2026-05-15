package com.example.examsystembackend.record.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AdminExamRecordPageVO {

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
}
