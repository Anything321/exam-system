package com.example.examsystembackend.exam.service;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.exam.dto.StudentExamQueryDTO;
import com.example.examsystembackend.exam.vo.StudentExamVO;

public interface StudentExamService {

    PageResult<StudentExamVO> pageExams(StudentExamQueryDTO queryDTO);

    StudentExamVO getExam(Long id);
}
