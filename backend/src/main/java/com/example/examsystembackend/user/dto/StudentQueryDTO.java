package com.example.examsystembackend.user.dto;

import lombok.Data;

@Data
public class StudentQueryDTO {

    private Long current = 1L;

    private Long size = 10L;

    private String username;

    private String realName;

    private String studentNo;

    private Integer status;
}
