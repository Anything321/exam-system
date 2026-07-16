package com.example.examsystembackend.question.vo;

import lombok.Data;

@Data
public class QuestionOptionVO {

    private Long id;

    private String optionKey;

    private String optionContent;

    private Integer sortNo;
}
