package com.example.examsystembackend.exam.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.examsystembackend.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_question_rule")
public class ExamQuestionRule extends BaseEntity {

    private Long examId;

    private String questionType;

    private Integer questionCount;

    private BigDecimal scorePerQuestion;

    private String difficulty;

    @TableLogic
    private Integer delFlag;
}
