package com.example.examsystembackend.exam.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ExamQueryDTO {

    private String examName;

    private String status;

    private LocalDateTime startTimeFrom;

    private LocalDateTime startTimeTo;

    private Long pageNum = 1L;

    private Long pageSize = 10L;
}
