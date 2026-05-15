package com.example.examsystembackend.exam.service;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.exam.dto.ExamCreateDTO;
import com.example.examsystembackend.exam.dto.ExamQueryDTO;
import com.example.examsystembackend.exam.dto.ExamUpdateDTO;
import com.example.examsystembackend.exam.vo.ExamVO;

public interface ExamService {

    Long createExam(ExamCreateDTO createDTO);

    void updateExam(Long id, ExamUpdateDTO updateDTO);

    ExamVO getExam(Long id);

    PageResult<ExamVO> pageExams(ExamQueryDTO queryDTO);

    void publishExam(Long id);

    void finishExam(Long id);
}
