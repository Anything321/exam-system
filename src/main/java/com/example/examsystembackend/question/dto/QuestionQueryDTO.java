package com.example.examsystembackend.question.dto;

import lombok.Data;

@Data
public class QuestionQueryDTO {

    private String questionType;

    private String difficulty;

    private Integer status;

    private String keyword;

    private Long pageNum = 1L;

    private Long pageSize = 10L;
}
