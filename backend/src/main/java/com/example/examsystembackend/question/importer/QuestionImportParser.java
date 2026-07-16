package com.example.examsystembackend.question.importer;

import com.example.examsystembackend.common.exception.BusinessException;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class QuestionImportParser {

    private static final int OPTION_START_INDEX = 6;
    private static final int OPTION_END_INDEX = 11;

    private final DataFormatter dataFormatter = new DataFormatter();

    public List<QuestionExcelRow> parse(MultipartFile file) {
        validateFile(file);
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getNumberOfSheets() == 0 ? null : workbook.getSheetAt(0);
            if (sheet == null) {
                return List.of();
            }
            List<QuestionExcelRow> rows = new ArrayList<>();
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (isEmptyRow(row)) {
                    continue;
                }
                rows.add(toQuestionExcelRow(rowIndex + 1, row));
            }
            return rows;
        } catch (IOException exception) {
            throw new BusinessException("Excel文件读取失败");
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        String filename = file.getOriginalFilename();
        if (!StringUtils.hasText(filename) || !filename.toLowerCase().endsWith(".xlsx")) {
            throw new BusinessException("仅支持xlsx文件");
        }
    }

    private QuestionExcelRow toQuestionExcelRow(Integer rowIndex, Row row) {
        QuestionExcelRow excelRow = new QuestionExcelRow();
        excelRow.setRowIndex(rowIndex);
        excelRow.setQuestionType(readCell(row, 0));
        excelRow.setDifficulty(readCell(row, 1));
        excelRow.setTitle(readCell(row, 2));
        excelRow.setScore(parseScore(readCell(row, 3)));
        excelRow.setAnswer(readCell(row, 4));
        excelRow.setAnalysis(readCell(row, 5));
        for (int i = OPTION_START_INDEX; i <= OPTION_END_INDEX; i++) {
            String optionContent = readCell(row, i);
            if (StringUtils.hasText(optionContent)) {
                excelRow.getOptionContents().add(optionContent.trim());
            }
        }
        return excelRow;
    }

    private BigDecimal parseScore(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private boolean isEmptyRow(Row row) {
        if (row == null) {
            return true;
        }
        for (int i = 0; i <= OPTION_END_INDEX; i++) {
            if (StringUtils.hasText(readCell(row, i))) {
                return false;
            }
        }
        return true;
    }

    private String readCell(Row row, int cellIndex) {
        if (row == null || row.getCell(cellIndex) == null) {
            return null;
        }
        String value = dataFormatter.formatCellValue(row.getCell(cellIndex));
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
