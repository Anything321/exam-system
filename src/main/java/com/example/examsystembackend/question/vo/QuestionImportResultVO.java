package com.example.examsystembackend.question.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class QuestionImportResultVO {

    private Integer totalCount = 0;

    private Integer successCount = 0;

    private Integer failCount = 0;

    private List<QuestionImportFailVO> failList = new ArrayList<>();

    public void increaseTotalCount() {
        totalCount++;
    }

    public void increaseSuccessCount() {
        successCount++;
    }

    public void addFail(Integer rowIndex, String title, String reason) {
        failCount++;
        failList.add(new QuestionImportFailVO(rowIndex, title, reason));
    }
}
