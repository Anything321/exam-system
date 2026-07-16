package com.example.examsystembackend.user.service;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.user.dto.StudentCreateDTO;
import com.example.examsystembackend.user.dto.StudentQueryDTO;
import com.example.examsystembackend.user.dto.StudentStatusDTO;
import com.example.examsystembackend.user.dto.StudentUpdateDTO;
import com.example.examsystembackend.user.vo.StudentVO;

public interface StudentAdminService {

    PageResult<StudentVO> pageStudents(StudentQueryDTO queryDTO);

    Long createStudent(StudentCreateDTO createDTO);

    void updateStudent(Long studentId, StudentUpdateDTO updateDTO);

    void updateStudentStatus(Long studentId, StudentStatusDTO statusDTO);

    void resetPassword(Long studentId);

    void deleteStudent(Long studentId);
}
