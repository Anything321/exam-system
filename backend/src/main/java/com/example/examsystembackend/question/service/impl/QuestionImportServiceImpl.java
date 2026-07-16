package com.example.examsystembackend.question.service.impl;

import com.example.examsystembackend.common.context.UserContext;
import com.example.examsystembackend.common.enums.QuestionDifficultyEnum;
import com.example.examsystembackend.common.enums.QuestionTypeEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.question.entity.Question;
import com.example.examsystembackend.question.entity.QuestionOption;
import com.example.examsystembackend.question.importer.QuestionExcelRow;
import com.example.examsystembackend.question.importer.QuestionImportParser;
import com.example.examsystembackend.question.mapper.QuestionMapper;
import com.example.examsystembackend.question.mapper.QuestionOptionMapper;
import com.example.examsystembackend.question.service.QuestionImportService;
import com.example.examsystembackend.question.vo.QuestionImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class QuestionImportServiceImpl implements QuestionImportService {

    private static final List<String> OPTION_KEYS = List.of("A", "B", "C", "D", "E", "F");

    private final QuestionImportParser questionImportParser;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final TransactionTemplate transactionTemplate;

    public QuestionImportServiceImpl(
            QuestionImportParser questionImportParser,
            QuestionMapper questionMapper,
            QuestionOptionMapper questionOptionMapper,
            TransactionTemplate transactionTemplate
    ) {
        this.questionImportParser = questionImportParser;
        this.questionMapper = questionMapper;
        this.questionOptionMapper = questionOptionMapper;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public QuestionImportResultVO importQuestions(MultipartFile file) {
        // 采用部分成功策略：每一行独立事务，单行失败不会影响其他合法题目导入。
        List<QuestionExcelRow> rows = questionImportParser.parse(file);
        QuestionImportResultVO result = new QuestionImportResultVO();
        for (QuestionExcelRow row : rows) {
            result.increaseTotalCount();
            try {
                transactionTemplate.executeWithoutResult(status -> saveOneRow(row));
                result.increaseSuccessCount();
            } catch (BusinessException exception) {
                result.addFail(row.getRowIndex(), row.getTitle(), exception.getMessage());
            } catch (Exception exception) {
                result.addFail(row.getRowIndex(), row.getTitle(), "题目保存失败");
            }
        }
        return result;
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("题目导入模板");
            writeRow(sheet, 0, "题型", "难度", "题干", "分值", "标准答案", "解析",
                    "选项A", "选项B", "选项C", "选项D", "选项E", "选项F");
            writeRow(sheet, 1, "单选题", "简单", "Java 中哪个关键字用于定义类？", "2", "A",
                    "class 用于定义类。", "class", "interface", "enum", "package");
            writeRow(sheet, 2, "多选题", "简单", "以下哪些属于 Java 基本数据类型？", "3", "A,B",
                    "int、boolean、double 都是基本数据类型。", "int", "boolean", "double", "String");
            writeRow(sheet, 3, "判断题", "简单", "Java 是一种面向对象编程语言。", "2", "TRUE",
                    "Java 支持面向对象编程。");
            writeRow(sheet, 4, "填空题", "简单", "Spring Boot 默认配置文件名称是 ____。", "3",
                    "application.yml", "Spring Boot 常用 application.yml 或 application.properties。");
            for (int i = 0; i < 12; i++) {
                sheet.autoSizeColumn(i);
            }

            String filename = URLEncoder.encode("题目导入模板.xlsx", StandardCharsets.UTF_8)
                    .replace("+", "%20");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename);
            workbook.write(response.getOutputStream());
        } catch (IOException exception) {
            throw new BusinessException("模板下载失败");
        }
    }

    private void saveOneRow(QuestionExcelRow row) {
        QuestionPayload payload = validateRow(row);
        Question question = new Question();
        question.setQuestionType(payload.questionType());
        question.setDifficulty(payload.difficulty());
        question.setTitle(row.getTitle().trim());
        question.setScore(row.getScore());
        question.setAnswer(payload.answer());
        question.setAnalysis(row.getAnalysis());
        question.setStatus(1);
        question.setCreateUserId(UserContext.getUserId());
        question.setDelFlag(0);
        questionMapper.insert(question);

        for (OptionPayload option : payload.options()) {
            QuestionOption questionOption = new QuestionOption();
            questionOption.setQuestionId(question.getId());
            questionOption.setOptionKey(option.optionKey());
            questionOption.setOptionContent(option.optionContent());
            questionOption.setSortNo(option.sortNo());
            questionOption.setDelFlag(0);
            questionOptionMapper.insert(questionOption);
        }
    }

    private QuestionPayload validateRow(QuestionExcelRow row) {
        String questionType = normalizeQuestionType(row.getQuestionType());
        String difficulty = normalizeDifficulty(row.getDifficulty());
        validateBase(row);

        return switch (QuestionTypeEnum.valueOf(questionType)) {
            case SINGLE -> validateSingle(row, questionType, difficulty);
            case MULTIPLE -> validateMultiple(row, questionType, difficulty);
            case JUDGE -> validateJudge(row, questionType, difficulty);
            case FILL -> validateFill(row, questionType, difficulty);
        };
    }

    private void validateBase(QuestionExcelRow row) {
        if (!StringUtils.hasText(row.getTitle())) {
            throw new BusinessException("题干不能为空");
        }
        if (row.getScore() == null || row.getScore().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("分值必须大于 0");
        }
        if (!StringUtils.hasText(row.getAnswer())) {
            throw new BusinessException("标准答案不能为空");
        }
    }

    private QuestionPayload validateSingle(QuestionExcelRow row, String questionType, String difficulty) {
        List<OptionPayload> options = buildOptions(row.getOptionContents());
        if (options.size() < 2) {
            throw new BusinessException("单选题至少需要 2 个选项");
        }
        String answer = row.getAnswer().trim().toUpperCase(Locale.ROOT);
        if (!optionKeySet(options).contains(answer)) {
            throw new BusinessException("单选题答案必须是已有选项");
        }
        return new QuestionPayload(questionType, difficulty, answer, options);
    }

    private QuestionPayload validateMultiple(QuestionExcelRow row, String questionType, String difficulty) {
        List<OptionPayload> options = buildOptions(row.getOptionContents());
        if (options.size() < 2) {
            throw new BusinessException("多选题至少需要 2 个选项");
        }
        Set<String> optionKeys = optionKeySet(options);
        List<String> answers = new ArrayList<>();
        Set<String> uniqueAnswers = new HashSet<>();
        for (String part : row.getAnswer().replace('，', ',').split(",")) {
            String answer = part.trim().toUpperCase(Locale.ROOT);
            if (!StringUtils.hasText(answer) || !optionKeys.contains(answer)) {
                throw new BusinessException("多选题答案必须是已有选项");
            }
            if (uniqueAnswers.add(answer)) {
                answers.add(answer);
            }
        }
        if (answers.isEmpty()) {
            throw new BusinessException("标准答案不能为空");
        }
        return new QuestionPayload(questionType, difficulty, String.join(",", answers), options);
    }

    private QuestionPayload validateJudge(QuestionExcelRow row, String questionType, String difficulty) {
        String answer = normalizeJudgeAnswer(row.getAnswer());
        List<OptionPayload> options = List.of(
                new OptionPayload("TRUE", "正确", 1),
                new OptionPayload("FALSE", "错误", 2)
        );
        return new QuestionPayload(questionType, difficulty, answer, options);
    }

    private QuestionPayload validateFill(QuestionExcelRow row, String questionType, String difficulty) {
        return new QuestionPayload(questionType, difficulty, row.getAnswer().trim(), List.of());
    }

    private String normalizeQuestionType(String value) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("题型不能为空");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "SINGLE", "单选题", "单选" -> QuestionTypeEnum.SINGLE.name();
            case "MULTIPLE", "多选题", "多选" -> QuestionTypeEnum.MULTIPLE.name();
            case "JUDGE", "判断题", "判断" -> QuestionTypeEnum.JUDGE.name();
            case "FILL", "填空题", "填空" -> QuestionTypeEnum.FILL.name();
            default -> throw new BusinessException("题型不合法");
        };
    }

    private String normalizeDifficulty(String value) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("难度不能为空");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "EASY", "简单" -> QuestionDifficultyEnum.EASY.name();
            case "NORMAL", "普通", "中等" -> QuestionDifficultyEnum.NORMAL.name();
            case "HARD", "困难" -> QuestionDifficultyEnum.HARD.name();
            default -> throw new BusinessException("难度不合法");
        };
    }

    private String normalizeJudgeAnswer(String value) {
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "TRUE", "正确", "对", "是" -> "TRUE";
            case "FALSE", "错误", "错", "否" -> "FALSE";
            default -> throw new BusinessException("判断题答案只能是 TRUE 或 FALSE");
        };
    }

    private List<OptionPayload> buildOptions(List<String> optionContents) {
        if (CollectionUtils.isEmpty(optionContents)) {
            return List.of();
        }
        List<OptionPayload> options = new ArrayList<>();
        for (int i = 0; i < optionContents.size() && i < OPTION_KEYS.size(); i++) {
            options.add(new OptionPayload(OPTION_KEYS.get(i), optionContents.get(i), i + 1));
        }
        return options;
    }

    private Set<String> optionKeySet(List<OptionPayload> options) {
        return options.stream()
                .map(OptionPayload::optionKey)
                .collect(java.util.stream.Collectors.toSet());
    }

    private void writeRow(Sheet sheet, int rowIndex, String... values) {
        Row row = sheet.createRow(rowIndex);
        for (int i = 0; i < values.length; i++) {
            row.createCell(i).setCellValue(values[i]);
        }
    }

    private record QuestionPayload(
            String questionType,
            String difficulty,
            String answer,
            List<OptionPayload> options
    ) {
    }

    private record OptionPayload(String optionKey, String optionContent, Integer sortNo) {
    }
}
