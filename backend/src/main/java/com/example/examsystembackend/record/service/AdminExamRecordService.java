package com.example.examsystembackend.record.service;

import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.record.dto.AdminExamRecordQueryDTO;
import com.example.examsystembackend.record.vo.AdminExamRecordDetailVO;
import com.example.examsystembackend.record.vo.AdminExamRecordPageVO;

public interface AdminExamRecordService {

    PageResult<AdminExamRecordPageVO> pageExamRecords(Long examId, AdminExamRecordQueryDTO queryDTO);

    AdminExamRecordDetailVO getRecordDetail(Long recordId);
}
