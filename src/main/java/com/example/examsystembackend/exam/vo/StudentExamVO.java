package com.example.examsystembackend.exam.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class StudentExamVO {

    private Long examId;

    private String examName;

    private String description;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer durationMinutes;

    private BigDecimal totalScore;

    private BigDecimal passScore;

    private String status;

    private String examTimeStatus;

    private String studentRecordStatus;

    private Long recordId;

    private List<StudentExamRuleVO> rules;

    private LocalDateTime createTime;
}
