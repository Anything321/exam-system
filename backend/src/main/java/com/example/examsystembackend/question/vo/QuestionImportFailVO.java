package com.example.examsystembackend.question.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionImportFailVO {

    private Integer rowIndex;

    private String title;

    private String reason;
}
