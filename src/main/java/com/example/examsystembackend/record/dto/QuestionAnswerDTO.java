package com.example.examsystembackend.record.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QuestionAnswerDTO {

    @NotNull(message = "题目ID不能为空")
    private Long recordQuestionId;

    private String studentAnswer;
}
