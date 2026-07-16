package com.example.examsystembackend.exam.dto;

import lombok.Data;

@Data
public class StudentExamQueryDTO {

    private String examName;

    private Long pageNum = 1L;

    private Long pageSize = 10L;
}
