package com.example.examsystembackend.record.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.exam.entity.Exam;
import com.example.examsystembackend.exam.mapper.ExamMapper;
import com.example.examsystembackend.record.entity.ExamRecord;
import com.example.examsystembackend.record.entity.ExamRecordQuestion;
import com.example.examsystembackend.record.mapper.ExamRecordMapper;
import com.example.examsystembackend.record.mapper.ExamRecordQuestionMapper;
import com.example.examsystembackend.record.service.AdminExamRecordExportService;
import com.example.examsystembackend.user.entity.SysUser;
import com.example.examsystembackend.user.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminExamRecordExportServiceImpl implements AdminExamRecordExportService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ExamMapper examMapper;
    private final ExamRecordMapper examRecordMapper;
    private final ExamRecordQuestionMapper examRecordQuestionMapper;
    private final SysUserMapper sysUserMapper;

    public AdminExamRecordExportServiceImpl(
            ExamMapper examMapper,
            ExamRecordMapper examRecordMapper,
            ExamRecordQuestionMapper examRecordQuestionMapper,
            SysUserMapper sysUserMapper
    ) {
        this.examMapper = examMapper;
        this.examRecordMapper = examRecordMapper;
        this.examRecordQuestionMapper = examRecordQuestionMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public void exportExamRecords(Long examId, Boolean includeDetail, HttpServletResponse response) {
        // 导出只读取考试记录和答题快照；Long ID 以文本写入 Excel，避免精度和科学计数法问题。
        Exam exam = getExistingExam(examId);
        List<ExamRecord> records = listSortedRecords(examId);
        Map<Long, SysUser> userMap = listUserMap(records.stream().map(ExamRecord::getStudentId).toList());

        try (Workbook workbook = new XSSFWorkbook()) {
            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));

            writeSummarySheet(workbook, textStyle, exam, records, userMap);
            if (Boolean.TRUE.equals(includeDetail)) {
                writeDetailSheet(workbook, textStyle, exam, records, userMap);
            }
            writeWorkbook(response, workbook, buildFilename(exam.getExamName()));
        } catch (IOException exception) {
            throw new BusinessException("成绩导出失败");
        }
    }

    private Exam getExistingExam(Long examId) {
        if (examId == null) {
            throw new BusinessException("考试不存在");
        }
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        return exam;
    }

    private List<ExamRecord> listSortedRecords(Long examId) {
        List<ExamRecord> records = examRecordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getExamId, examId));
        return records.stream()
                .sorted(Comparator
                        .comparing(ExamRecord::getSubmitTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ExamRecord::getStartTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private Map<Long, SysUser> listUserMap(List<Long> studentIds) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return new HashMap<>();
        }
        return sysUserMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user, (left, right) -> left));
    }

    private void writeSummarySheet(
            Workbook workbook,
            CellStyle textStyle,
            Exam exam,
            List<ExamRecord> records,
            Map<Long, SysUser> userMap
    ) {
        Sheet sheet = workbook.createSheet("成绩汇总");
        writeRow(sheet, 0, textStyle, "考试ID", "考试名称", "考试状态", "记录ID", "学生ID", "用户名",
                "学生姓名", "记录状态", "总分", "及格分", "是否通过", "开始时间", "提交时间");
        int rowIndex = 1;
        for (ExamRecord record : records) {
            SysUser user = userMap.get(record.getStudentId());
            writeRow(sheet, rowIndex++, textStyle,
                    toText(exam.getId()),
                    exam.getExamName(),
                    exam.getStatus(),
                    toText(record.getId()),
                    toText(record.getStudentId()),
                    user == null ? null : user.getUsername(),
                    user == null ? null : user.getRealName(),
                    record.getStatus(),
                    toText(record.getTotalScore()),
                    toText(exam.getPassScore()),
                    toPassedText(record.getTotalScore(), exam.getPassScore()),
                    toText(record.getStartTime()),
                    toText(record.getSubmitTime())
            );
        }
        autoSizeColumns(sheet, 13);
    }

    private void writeDetailSheet(
            Workbook workbook,
            CellStyle textStyle,
            Exam exam,
            List<ExamRecord> records,
            Map<Long, SysUser> userMap
    ) {
        Sheet sheet = workbook.createSheet("答题明细");
        writeRow(sheet, 0, textStyle, "考试ID", "考试名称", "记录ID", "学生ID", "用户名", "学生姓名",
                "题号", "题型", "题干", "题目分值", "学生答案", "标准答案", "是否正确", "实际得分", "解析");
        if (CollectionUtils.isEmpty(records)) {
            autoSizeColumns(sheet, 15);
            return;
        }

        List<Long> recordIds = records.stream().map(ExamRecord::getId).toList();
        Map<Long, ExamRecord> recordMap = records.stream()
                .collect(Collectors.toMap(ExamRecord::getId, record -> record));
        List<ExamRecordQuestion> questions = examRecordQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestion>()
                        .in(ExamRecordQuestion::getRecordId, recordIds)
                        .orderByAsc(ExamRecordQuestion::getRecordId)
                        .orderByAsc(ExamRecordQuestion::getSortNo)
                        .orderByAsc(ExamRecordQuestion::getId)
        );

        int rowIndex = 1;
        for (ExamRecordQuestion question : questions) {
            ExamRecord record = recordMap.get(question.getRecordId());
            if (record == null) {
                continue;
            }
            SysUser user = userMap.get(record.getStudentId());
            writeRow(sheet, rowIndex++, textStyle,
                    toText(exam.getId()),
                    exam.getExamName(),
                    toText(record.getId()),
                    toText(record.getStudentId()),
                    user == null ? null : user.getUsername(),
                    user == null ? null : user.getRealName(),
                    toText(question.getSortNo()),
                    question.getQuestionType(),
                    question.getQuestionTitle(),
                    toText(question.getQuestionScore()),
                    question.getStudentAnswer(),
                    question.getStandardAnswer(),
                    toCorrectText(question.getIsCorrect()),
                    toText(question.getActualScore()),
                    null
            );
        }
        autoSizeColumns(sheet, 15);
    }

    private void writeWorkbook(HttpServletResponse response, Workbook workbook, String filename) throws IOException {
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename);
        workbook.write(response.getOutputStream());
    }

    private String buildFilename(String examName) {
        String safeExamName = examName == null ? "考试" : examName.replaceAll("[\\\\/:*?\"<>|]", "_");
        return "成绩导出_" + safeExamName + "_" + LocalDateTime.now().format(FILE_TIME_FORMATTER) + ".xlsx";
    }

    private void writeRow(Sheet sheet, int rowIndex, CellStyle textStyle, String... values) {
        Row row = sheet.createRow(rowIndex);
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellStyle(textStyle);
            cell.setCellValue(values[i] == null ? "" : values[i]);
        }
    }

    private void autoSizeColumns(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private String toText(Long value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String toText(Integer value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String toText(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private String toText(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_TIME_FORMATTER);
    }

    private String toPassedText(BigDecimal totalScore, BigDecimal passScore) {
        if (totalScore == null || passScore == null) {
            return "-";
        }
        return totalScore.compareTo(passScore) >= 0 ? "通过" : "未通过";
    }

    private String toCorrectText(Integer isCorrect) {
        if (isCorrect == null) {
            return "-";
        }
        return Integer.valueOf(1).equals(isCorrect) ? "正确" : "错误";
    }
}
