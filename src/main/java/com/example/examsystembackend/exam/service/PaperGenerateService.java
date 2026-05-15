package com.example.examsystembackend.exam.service;

import com.example.examsystembackend.exam.vo.ExamPaperVO;
import com.example.examsystembackend.record.dto.AnswerSaveDTO;
import com.example.examsystembackend.record.vo.ExamResultVO;
import com.example.examsystembackend.record.vo.ExamSubmitResultVO;

public interface PaperGenerateService {

    ExamPaperVO startExam(Long examId);

    ExamPaperVO getCurrentPaper(Long recordId);

    void saveAnswers(Long recordId, AnswerSaveDTO saveDTO);

    ExamSubmitResultVO submitExam(Long recordId);

    ExamResultVO getExamResult(Long recordId);
}
