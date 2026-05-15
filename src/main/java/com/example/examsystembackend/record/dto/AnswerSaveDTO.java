package com.example.examsystembackend.record.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class AnswerSaveDTO {

    @Valid
    @NotNull(message = "答案列表不能为空")
    private List<QuestionAnswerDTO> answers;
}
