package com.example.examsystembackend.record.controller;

import com.example.examsystembackend.record.service.AdminExamRecordExportService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/exams")
public class AdminExamRecordExportController {

    // 成绩导出直接写 Excel 文件流，因此接口返回 void，不走普通 JSON Result。
    private final AdminExamRecordExportService adminExamRecordExportService;

    public AdminExamRecordExportController(AdminExamRecordExportService adminExamRecordExportService) {
        this.adminExamRecordExportService = adminExamRecordExportService;
    }

    @GetMapping("/{examId}/records/export")
    public void exportExamRecords(
            @PathVariable Long examId,
            @RequestParam(defaultValue = "false") Boolean includeDetail,
            HttpServletResponse response
    ) {
        adminExamRecordExportService.exportExamRecords(examId, includeDetail, response);
    }
}
