package com.example.examsystembackend.common.exception;

import com.example.examsystembackend.common.enums.ResultCodeEnum;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    // 业务异常只表达可预期的业务失败，例如题目不存在、考试已提交、权限不足等。
    private final Integer code;

    private final String message;

    public BusinessException(String message) {
        this(ResultCodeEnum.BAD_REQUEST.getCode(), message);
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    public BusinessException(ResultCodeEnum resultCodeEnum) {
        this(resultCodeEnum.getCode(), resultCodeEnum.getMessage());
    }
}
