package com.example.examsystembackend.question.controller;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.common.result.Result;
import com.example.examsystembackend.question.dto.QuestionCreateDTO;
import com.example.examsystembackend.question.dto.QuestionQueryDTO;
import com.example.examsystembackend.question.dto.QuestionUpdateDTO;
import com.example.examsystembackend.question.service.QuestionService;
import com.example.examsystembackend.question.vo.QuestionVO;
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
@RequestMapping("/admin/questions")
public class AdminQuestionController {

    // 管理端题库接口：负责题目的增删改查，具体题型校验放在 Service 层。
    private final QuestionService questionService;

    public AdminQuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    public Result<Long> createQuestion(@Valid @RequestBody QuestionCreateDTO createDTO) {
        return Result.success(questionService.createQuestion(createDTO));
    }

    @PutMapping("/{id}")
    public Result<Void> updateQuestion(@PathVariable Long id, @Valid @RequestBody QuestionUpdateDTO updateDTO) {
        questionService.updateQuestion(id, updateDTO);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteQuestion(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<QuestionVO> getQuestion(@PathVariable Long id) {
        return Result.success(questionService.getQuestion(id));
    }

    @GetMapping("/page")
    public Result<PageResult<QuestionVO>> pageQuestions(@ModelAttribute QuestionQueryDTO queryDTO) {
        return Result.success(questionService.pageQuestions(queryDTO));
    }
}
