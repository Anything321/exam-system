package com.example.examsystembackend.exam.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExamVO {

    private Long id;

    private String examName;

    private String description;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer durationMinutes;

    private BigDecimal totalScore;

    private BigDecimal passScore;

    private String status;

    private Long createUserId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private List<ExamRuleVO> rules;
}
