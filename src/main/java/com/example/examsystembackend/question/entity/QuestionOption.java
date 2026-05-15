package com.example.examsystembackend.question.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.examsystembackend.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_option")
public class QuestionOption extends BaseEntity {

    private Long questionId;

    private String optionKey;

    private String optionContent;

    private Integer sortNo;

    @TableLogic
    private Integer delFlag;
}
