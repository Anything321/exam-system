package com.example.examsystembackend.user.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StudentStatusDTO {

    @NotNull(message = "状态值不能为空")
    private Integer status;
}
