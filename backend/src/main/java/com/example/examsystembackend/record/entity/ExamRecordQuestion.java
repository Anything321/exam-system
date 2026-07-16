package com.example.examsystembackend.record.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.examsystembackend.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_record_question")
public class ExamRecordQuestion extends BaseEntity {

    private Long recordId;

    private Long examId;

    private Long studentId;

    private Long questionId;

    private String questionType;

    private String questionTitle;

    private BigDecimal questionScore;

    private String standardAnswer;

    private String studentAnswer;

    private Integer isCorrect;

    private BigDecimal actualScore;

    private Integer sortNo;

    @TableLogic
    private Integer delFlag;
}
