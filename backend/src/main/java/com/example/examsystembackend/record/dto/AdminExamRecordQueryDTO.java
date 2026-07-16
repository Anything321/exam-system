package com.example.examsystembackend.record.dto;

import lombok.Data;

@Data
public class AdminExamRecordQueryDTO {

    private String studentKeyword;

    private String status;

    private Boolean passed;

    private Long pageNum = 1L;

    private Long pageSize = 10L;
}
