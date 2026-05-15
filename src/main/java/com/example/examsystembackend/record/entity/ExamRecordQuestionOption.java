package com.example.examsystembackend.record.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.examsystembackend.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_record_question_option")
public class ExamRecordQuestionOption extends BaseEntity {

    private Long recordQuestionId;

    private String optionKey;

    private String optionContent;

    private Integer sortNo;

    @TableLogic
    private Integer delFlag;
}
