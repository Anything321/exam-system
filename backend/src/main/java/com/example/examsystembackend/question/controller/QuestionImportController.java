package com.example.examsystembackend.question.controller;

import com.example.examsystembackend.common.enums.ResultCodeEnum;
import com.example.examsystembackend.common.result.Result;
import com.example.examsystembackend.question.service.QuestionImportService;
import com.example.examsystembackend.question.vo.QuestionImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/admin/questions/import")
public class QuestionImportController {

    // 题目导入接口只处理 Excel 文件和模板下载，导入校验细节放在 Service 层。
    private final QuestionImportService questionImportService;

    public QuestionImportController(QuestionImportService questionImportService) {
        this.questionImportService = questionImportService;
    }

    @PostMapping
    public Result<QuestionImportResultVO> importQuestions(@RequestParam("file") MultipartFile file) {
        return new Result<>(ResultCodeEnum.SUCCESS.getCode(), "导入完成", questionImportService.importQuestions(file));
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        questionImportService.downloadTemplate(response);
    }
}
