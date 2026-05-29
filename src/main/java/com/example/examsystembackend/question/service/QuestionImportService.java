package com.example.examsystembackend.question.service;

import com.example.examsystembackend.question.vo.QuestionImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

public interface QuestionImportService {

    QuestionImportResultVO importQuestions(MultipartFile file);

    void downloadTemplate(HttpServletResponse response);
}
