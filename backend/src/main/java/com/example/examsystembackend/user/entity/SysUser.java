package com.example.examsystembackend.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.examsystembackend.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    private String username;

    private String password;

    private String realName;

    @TableField("student_no")
    private String studentNo;

    @TableField("phone")
    private String phone;

    @TableField("email")
    private String email;

    private String role;

    private Integer status;

    @TableLogic
    private Integer delFlag;
}
