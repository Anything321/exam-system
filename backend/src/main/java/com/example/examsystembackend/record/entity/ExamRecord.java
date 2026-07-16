package com.example.examsystembackend.record.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.examsystembackend.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_record")
public class ExamRecord extends BaseEntity {

    private Long examId;

    private Long studentId;

    private String status;

    private LocalDateTime startTime;

    private LocalDateTime submitTime;

    private BigDecimal totalScore;

    private Integer correctCount;

    private Integer wrongCount;

    @TableLogic
    private Integer delFlag;
}
