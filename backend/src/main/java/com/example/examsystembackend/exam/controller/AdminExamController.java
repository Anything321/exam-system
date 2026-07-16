package com.example.examsystembackend.exam.controller;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.common.result.Result;
import com.example.examsystembackend.exam.dto.ExamCreateDTO;
import com.example.examsystembackend.exam.dto.ExamQueryDTO;
import com.example.examsystembackend.exam.dto.ExamUpdateDTO;
import com.example.examsystembackend.exam.service.ExamService;
import com.example.examsystembackend.exam.vo.ExamVO;
import com.example.examsystembackend.record.dto.AdminExamRecordQueryDTO;
import com.example.examsystembackend.record.service.AdminExamRecordService;
import com.example.examsystembackend.record.vo.AdminExamRecordDetailVO;
import com.example.examsystembackend.record.vo.AdminExamRecordPageVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/exams")
public class AdminExamController {

    // 管理端考试入口：考试配置、发布结束、成绩记录查看都从这里进入。
    private final ExamService examService;
    private final AdminExamRecordService adminExamRecordService;

    public AdminExamController(ExamService examService, AdminExamRecordService adminExamRecordService) {
        this.examService = examService;
        this.adminExamRecordService = adminExamRecordService;
    }

    @PostMapping
    public Result<Long> createExam(@Valid @RequestBody ExamCreateDTO createDTO) {
        return Result.success(examService.createExam(createDTO));
    }

    @PutMapping("/{id}")
    public Result<Void> updateExam(@PathVariable Long id, @Valid @RequestBody ExamUpdateDTO updateDTO) {
        examService.updateExam(id, updateDTO);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<ExamVO> getExam(@PathVariable Long id) {
        return Result.success(examService.getExam(id));
    }

    @GetMapping("/page")
    public Result<PageResult<ExamVO>> pageExams(@ModelAttribute ExamQueryDTO queryDTO) {
        return Result.success(examService.pageExams(queryDTO));
    }

    @PostMapping("/{id}/publish")
    public Result<Void> publishExam(@PathVariable Long id) {
        examService.publishExam(id);
        return Result.success();
    }

    @PostMapping("/{id}/finish")
    public Result<Void> finishExam(@PathVariable Long id) {
        examService.finishExam(id);
        return Result.success();
    }

    @GetMapping("/{examId}/records/page")
    public Result<PageResult<AdminExamRecordPageVO>> pageExamRecords(
            @PathVariable Long examId,
            @ModelAttribute AdminExamRecordQueryDTO queryDTO
    ) {
        return Result.success(adminExamRecordService.pageExamRecords(examId, queryDTO));
    }

    @GetMapping("/records/{recordId}")
    public Result<AdminExamRecordDetailVO> getRecordDetail(@PathVariable Long recordId) {
        return Result.success(adminExamRecordService.getRecordDetail(recordId));
    }
}
