package com.example.examsystembackend.question.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.examsystembackend.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question")
public class Question extends BaseEntity {

    private String questionType;

    private String title;

    private String difficulty;

    private BigDecimal score;

    private String answer;

    private String analysis;

    private Integer status;

    private Long createUserId;

    @TableLogic
    private Integer delFlag;
}
