package com.example.examsystembackend.question.service;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.question.dto.QuestionCreateDTO;
import com.example.examsystembackend.question.dto.QuestionQueryDTO;
import com.example.examsystembackend.question.dto.QuestionUpdateDTO;
import com.example.examsystembackend.question.dto.StudentQuestionQueryDTO;
import com.example.examsystembackend.question.vo.QuestionVO;
import com.example.examsystembackend.question.vo.StudentQuestionVO;

public interface QuestionService {

    Long createQuestion(QuestionCreateDTO createDTO);

    void updateQuestion(Long id, QuestionUpdateDTO updateDTO);

    void deleteQuestion(Long id);

    QuestionVO getQuestion(Long id);

    PageResult<QuestionVO> pageQuestions(QuestionQueryDTO queryDTO);

    PageResult<StudentQuestionVO> studentPage(StudentQuestionQueryDTO queryDTO);

    StudentQuestionVO studentDetail(Long id);
}
