package com.example.examsystembackend.question.importer;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class QuestionExcelRow {

    private Integer rowIndex;

    private String questionType;

    private String difficulty;

    private String title;

    private BigDecimal score;

    private String answer;

    private String analysis;

    private List<String> optionContents = new ArrayList<>();
}
