package com.example.examsystembackend.user.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StudentVO {

    private Long id;

    private String username;

    private String realName;

    private String role;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
