package com.example.examsystembackend.question.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class QuestionVO {

    private Long id;

    private String title;

    private String questionType;

    private String difficulty;

    private BigDecimal score;

    private String answer;

    private String analysis;

    private Integer status;

    private Long createUserId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private List<QuestionOptionVO> options;
}
