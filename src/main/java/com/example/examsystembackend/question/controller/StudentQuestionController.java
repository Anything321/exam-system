package com.example.examsystembackend.question.controller;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.common.result.Result;
import com.example.examsystembackend.question.dto.StudentQuestionQueryDTO;
import com.example.examsystembackend.question.service.QuestionService;
import com.example.examsystembackend.question.vo.StudentQuestionVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/student/questions")
public class StudentQuestionController {

    private final QuestionService questionService;

    public StudentQuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping("/page")
    public Result<PageResult<StudentQuestionVO>> pageQuestions(@ModelAttribute StudentQuestionQueryDTO queryDTO) {
        return Result.success(questionService.studentPage(queryDTO));
    }

    @GetMapping("/{id}")
    public Result<StudentQuestionVO> getQuestion(@PathVariable Long id) {
        return Result.success(questionService.studentDetail(id));
    }
}
