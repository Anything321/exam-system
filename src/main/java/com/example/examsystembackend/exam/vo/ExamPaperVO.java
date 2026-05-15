package com.example.examsystembackend.exam.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExamPaperVO {

    private Long recordId;

    private Long examId;

    private String examName;

    private LocalDateTime startTime;

    private LocalDateTime deadlineTime;

    private Long remainSeconds;

    private List<ExamPaperQuestionVO> questions;
}
