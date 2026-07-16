package com.example.examsystembackend.question.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class StudentQuestionVO {

    private Long id;

    private String title;

    private String questionType;

    private String difficulty;

    private BigDecimal score;

    private String analysis;

    private List<StudentQuestionOptionVO> options;

    private LocalDateTime createTime;
}
