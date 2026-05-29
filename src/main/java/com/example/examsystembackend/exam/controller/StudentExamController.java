package com.example.examsystembackend.exam.controller;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.common.result.Result;
import com.example.examsystembackend.exam.dto.StudentExamQueryDTO;
import com.example.examsystembackend.exam.service.PaperGenerateService;
import com.example.examsystembackend.exam.service.StudentExamService;
import com.example.examsystembackend.exam.vo.ExamPaperVO;
import com.example.examsystembackend.exam.vo.StudentExamVO;
import com.example.examsystembackend.record.dto.AnswerSaveDTO;
import com.example.examsystembackend.record.vo.ExamResultVO;
import com.example.examsystembackend.record.vo.ExamSubmitResultVO;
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
@RequestMapping("/student/exams")
public class StudentExamController {

    // 学生考试入口：列表、开始考试、保存答案、提交、查看结果都在这里暴露。
    private final StudentExamService studentExamService;
    private final PaperGenerateService paperGenerateService;

    public StudentExamController(StudentExamService studentExamService, PaperGenerateService paperGenerateService) {
        this.studentExamService = studentExamService;
        this.paperGenerateService = paperGenerateService;
    }

    @GetMapping("/page")
    public Result<PageResult<StudentExamVO>> pageExams(@ModelAttribute StudentExamQueryDTO queryDTO) {
        return Result.success(studentExamService.pageExams(queryDTO));
    }

    @GetMapping("/{id}")
    public Result<StudentExamVO> getExam(@PathVariable Long id) {
        return Result.success(studentExamService.getExam(id));
    }

    @PostMapping("/{examId}/start")
    public Result<ExamPaperVO> startExam(@PathVariable Long examId) {
        return Result.success(paperGenerateService.startExam(examId));
    }

    @GetMapping("/records/{recordId}/paper")
    public Result<ExamPaperVO> getCurrentPaper(@PathVariable Long recordId) {
        return Result.success(paperGenerateService.getCurrentPaper(recordId));
    }

    @PutMapping("/records/{recordId}/answers")
    public Result<Void> saveAnswers(@PathVariable Long recordId, @Valid @RequestBody AnswerSaveDTO saveDTO) {
        paperGenerateService.saveAnswers(recordId, saveDTO);
        return Result.success();
    }

    @PostMapping("/records/{recordId}/submit")
    public Result<ExamSubmitResultVO> submitExam(@PathVariable Long recordId) {
        return Result.success(paperGenerateService.submitExam(recordId));
    }

    @GetMapping("/records/{recordId}/result")
    public Result<ExamResultVO> getExamResult(@PathVariable Long recordId) {
        return Result.success(paperGenerateService.getExamResult(recordId));
    }
}
