package com.example.examsystembackend.record.service;

import jakarta.servlet.http.HttpServletResponse;

public interface AdminExamRecordExportService {

    void exportExamRecords(Long examId, Boolean includeDetail, HttpServletResponse response);
}
