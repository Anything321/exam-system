package com.example.examsystembackend.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class StudentUpdateDTO {

    @NotBlank(message = "真实姓名不能为空")
    private String realName;

    private String studentNo;

    private String phone;

    private String email;

    private Integer status;
}
