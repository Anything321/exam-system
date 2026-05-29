package com.example.examsystembackend.user.controller;

import com.example.examsystembackend.common.enums.ResultCodeEnum;
import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.common.result.Result;
import com.example.examsystembackend.user.dto.StudentCreateDTO;
import com.example.examsystembackend.user.dto.StudentQueryDTO;
import com.example.examsystembackend.user.dto.StudentStatusDTO;
import com.example.examsystembackend.user.dto.StudentUpdateDTO;
import com.example.examsystembackend.user.service.StudentAdminService;
import com.example.examsystembackend.user.vo.StudentVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/students")
public class StudentAdminController {

    // 学生账号由管理员维护，不提供开放注册接口。
    private final StudentAdminService studentAdminService;

    public StudentAdminController(StudentAdminService studentAdminService) {
        this.studentAdminService = studentAdminService;
    }

    @GetMapping("/page")
    public Result<PageResult<StudentVO>> pageStudents(@ModelAttribute StudentQueryDTO queryDTO) {
        return Result.success(studentAdminService.pageStudents(queryDTO));
    }

    @PostMapping
    public Result<Long> createStudent(@Valid @RequestBody StudentCreateDTO createDTO) {
        return Result.success(studentAdminService.createStudent(createDTO));
    }

    @PutMapping("/{studentId}")
    public Result<Void> updateStudent(@PathVariable Long studentId, @Valid @RequestBody StudentUpdateDTO updateDTO) {
        studentAdminService.updateStudent(studentId, updateDTO);
        return Result.success();
    }

    @PutMapping("/{studentId}/status")
    public Result<Void> updateStudentStatus(
            @PathVariable Long studentId,
            @Valid @RequestBody StudentStatusDTO statusDTO
    ) {
        studentAdminService.updateStudentStatus(studentId, statusDTO);
        return Result.success();
    }

    @PutMapping("/{studentId}/password/reset")
    public Result<Void> resetPassword(@PathVariable Long studentId) {
        studentAdminService.resetPassword(studentId);
        return new Result<>(ResultCodeEnum.SUCCESS.getCode(), "密码已重置为 123456", null);
    }

    @DeleteMapping("/{studentId}")
    public Result<Void> deleteStudent(@PathVariable Long studentId) {
        studentAdminService.deleteStudent(studentId);
        return Result.success();
    }
}
