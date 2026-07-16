package com.example.examsystembackend.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.examsystembackend.common.context.UserContext;
import com.example.examsystembackend.common.enums.ExamRecordStatusEnum;
import com.example.examsystembackend.common.enums.ExamStatusEnum;
import com.example.examsystembackend.common.enums.QuestionTypeEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.exam.entity.Exam;
import com.example.examsystembackend.exam.entity.ExamQuestionRule;
import com.example.examsystembackend.exam.mapper.ExamMapper;
import com.example.examsystembackend.exam.mapper.ExamQuestionRuleMapper;
import com.example.examsystembackend.exam.service.PaperGenerateService;
import com.example.examsystembackend.exam.vo.ExamPaperOptionVO;
import com.example.examsystembackend.exam.vo.ExamPaperQuestionVO;
import com.example.examsystembackend.exam.vo.ExamPaperVO;
import com.example.examsystembackend.question.entity.Question;
import com.example.examsystembackend.question.entity.QuestionOption;
import com.example.examsystembackend.question.mapper.QuestionMapper;
import com.example.examsystembackend.question.mapper.QuestionOptionMapper;
import com.example.examsystembackend.record.entity.ExamRecord;
import com.example.examsystembackend.record.entity.ExamRecordQuestion;
import com.example.examsystembackend.record.entity.ExamRecordQuestionOption;
import com.example.examsystembackend.record.mapper.ExamRecordMapper;
import com.example.examsystembackend.record.mapper.ExamRecordQuestionMapper;
import com.example.examsystembackend.record.mapper.ExamRecordQuestionOptionMapper;
import com.example.examsystembackend.record.dto.AnswerSaveDTO;
import com.example.examsystembackend.record.dto.QuestionAnswerDTO;
import com.example.examsystembackend.record.vo.ExamSubmitResultVO;
import com.example.examsystembackend.record.vo.ExamResultOptionVO;
import com.example.examsystembackend.record.vo.ExamResultQuestionVO;
import com.example.examsystembackend.record.vo.ExamResultVO;
import com.example.examsystembackend.record.vo.QuestionSubmitResultVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PaperGenerateServiceImpl implements PaperGenerateService {

    private final ExamMapper examMapper;
    private final ExamQuestionRuleMapper examQuestionRuleMapper;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final ExamRecordMapper examRecordMapper;
    private final ExamRecordQuestionMapper examRecordQuestionMapper;
    private final ExamRecordQuestionOptionMapper examRecordQuestionOptionMapper;
    private final JdbcTemplate jdbcTemplate;

    public PaperGenerateServiceImpl(
            ExamMapper examMapper,
            ExamQuestionRuleMapper examQuestionRuleMapper,
            QuestionMapper questionMapper,
            QuestionOptionMapper questionOptionMapper,
            ExamRecordMapper examRecordMapper,
            ExamRecordQuestionMapper examRecordQuestionMapper,
            ExamRecordQuestionOptionMapper examRecordQuestionOptionMapper,
            JdbcTemplate jdbcTemplate
    ) {
        this.examMapper = examMapper;
        this.examQuestionRuleMapper = examQuestionRuleMapper;
        this.questionMapper = questionMapper;
        this.questionOptionMapper = questionOptionMapper;
        this.examRecordMapper = examRecordMapper;
        this.examRecordQuestionMapper = examRecordQuestionMapper;
        this.examRecordQuestionOptionMapper = examRecordQuestionOptionMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamPaperVO startExam(Long examId) {
        // 开始考试时生成个人试卷快照；已有 DOING 记录时直接返回原试卷，避免重复抽题。
        Long studentId = UserContext.getUserId();
        if (studentId == null) {
            throw new BusinessException("未登录或登录已过期");
        }

        Exam exam = validateExamCanStart(examId);
        List<ExamQuestionRule> rules = listRules(exam.getId());
        int expectedQuestionCount = calculateExpectedQuestionCount(rules);
        ExamRecord existingRecord = findRecord(examId, studentId);
        if (existingRecord != null) {
            validateRecordCanReturnPaper(existingRecord);
            if (countRecordQuestions(existingRecord.getId()) > 0) {
                return buildPaper(exam, existingRecord);
            }
            cleanupHalfRecord(existingRecord.getId());
        }

        ExamRecord record;
        try {
            record = createRecord(exam, studentId);
        } catch (DuplicateKeyException exception) {
            ExamRecord concurrentRecord = findRecord(examId, studentId);
            if (concurrentRecord == null) {
                throw exception;
            }
            validateRecordCanReturnPaper(concurrentRecord);
            if (countRecordQuestions(concurrentRecord.getId()) > 0) {
                return buildPaper(exam, concurrentRecord);
            }
            cleanupHalfRecord(concurrentRecord.getId());
            record = createRecord(exam, studentId);
        }
        generatePaperSnapshot(exam, record, rules);
        verifyGeneratedQuestionCount(record.getId(), expectedQuestionCount);
        return buildPaper(exam, record);
    }

    @Override
    public ExamPaperVO getCurrentPaper(Long recordId) {
        Long studentId = UserContext.getUserId();
        if (studentId == null) {
            throw new BusinessException("未登录或登录已过期");
        }
        if (recordId == null) {
            throw new BusinessException("考试记录不存在");
        }

        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("考试记录不存在");
        }
        if (!studentId.equals(record.getStudentId())) {
            throw new BusinessException("无权限访问该考试记录");
        }
        if (!ExamRecordStatusEnum.DOING.name().equals(record.getStatus())) {
            throw new BusinessException("考试已结束，不能继续答题");
        }

        Exam exam = examMapper.selectById(record.getExamId());
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        if (countRecordQuestions(record.getId()) == 0) {
            throw new BusinessException("试卷数据异常，请联系管理员");
        }
        return buildPaper(exam, record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAnswers(Long recordId, AnswerSaveDTO saveDTO) {
        Long studentId = UserContext.getUserId();
        if (studentId == null) {
            throw new BusinessException("未登录或登录已过期");
        }

        ExamRecord record = validateRecordForAnswer(recordId, studentId);
        Exam exam = examMapper.selectById(record.getExamId());
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        if (LocalDateTime.now().isAfter(calculateDeadlineTime(exam, record))) {
            throw new BusinessException("考试已结束，不能保存答案");
        }
        if (saveDTO == null || CollectionUtils.isEmpty(saveDTO.getAnswers())) {
            return;
        }

        Map<Long, ExamRecordQuestion> questionMap = listRecordQuestionMap(recordId);
        for (QuestionAnswerDTO answerDTO : saveDTO.getAnswers()) {
            ExamRecordQuestion recordQuestion = questionMap.get(answerDTO.getRecordQuestionId());
            if (recordQuestion == null) {
                throw new BusinessException("题目不存在");
            }
            String normalizedAnswer = normalizeStudentAnswer(recordQuestion, answerDTO.getStudentAnswer());
            ExamRecordQuestion update = new ExamRecordQuestion();
            update.setId(recordQuestion.getId());
            update.setStudentAnswer(normalizedAnswer);
            examRecordQuestionMapper.updateById(update);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamSubmitResultVO submitExam(Long recordId) {
        // 判分只使用试卷快照中的标准答案，不再查询原题库，保证历史试卷稳定。
        Long studentId = UserContext.getUserId();
        if (studentId == null) {
            throw new BusinessException("未登录或登录已过期");
        }

        ExamRecord record = validateRecordForSubmit(recordId, studentId);
        Exam exam = examMapper.selectById(record.getExamId());
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }

        List<ExamRecordQuestion> questions = examRecordQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestion>()
                        .eq(ExamRecordQuestion::getRecordId, recordId)
                        .orderByAsc(ExamRecordQuestion::getSortNo)
                        .orderByAsc(ExamRecordQuestion::getId)
        );
        if (CollectionUtils.isEmpty(questions)) {
            throw new BusinessException("试卷数据异常，请联系管理员");
        }

        BigDecimal totalScore = BigDecimal.ZERO;
        List<QuestionSubmitResultVO> results = new ArrayList<>();
        for (ExamRecordQuestion question : questions) {
            boolean correct = judgeQuestion(question);
            BigDecimal actualScore = correct ? question.getQuestionScore() : BigDecimal.ZERO;

            ExamRecordQuestion update = new ExamRecordQuestion();
            update.setId(question.getId());
            update.setIsCorrect(correct ? 1 : 0);
            update.setActualScore(actualScore);
            examRecordQuestionMapper.updateById(update);

            totalScore = totalScore.add(actualScore);
            results.add(toQuestionSubmitResultVO(question, correct, actualScore));
        }

        LocalDateTime submitTime = LocalDateTime.now();
        ExamRecord recordUpdate = new ExamRecord();
        recordUpdate.setId(record.getId());
        recordUpdate.setStatus(ExamRecordStatusEnum.SUBMITTED.name());
        recordUpdate.setSubmitTime(submitTime);
        recordUpdate.setTotalScore(totalScore);
        examRecordMapper.updateById(recordUpdate);

        ExamSubmitResultVO result = new ExamSubmitResultVO();
        result.setRecordId(record.getId());
        result.setExamId(record.getExamId());
        result.setExamName(exam.getExamName());
        result.setStatus(ExamRecordStatusEnum.SUBMITTED.name());
        result.setTotalScore(totalScore);
        result.setPassScore(exam.getPassScore());
        result.setPassed(totalScore.compareTo(exam.getPassScore()) >= 0);
        result.setSubmitTime(submitTime);
        result.setQuestionResults(results);
        return result;
    }

    @Override
    public ExamResultVO getExamResult(Long recordId) {
        Long studentId = UserContext.getUserId();
        if (studentId == null) {
            throw new BusinessException("未登录或登录已过期");
        }
        ExamRecord record = validateRecordForResult(recordId, studentId);
        Exam exam = examMapper.selectById(record.getExamId());
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }

        List<ExamRecordQuestion> questions = examRecordQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestion>()
                        .eq(ExamRecordQuestion::getRecordId, recordId)
                        .orderByAsc(ExamRecordQuestion::getSortNo)
                        .orderByAsc(ExamRecordQuestion::getId)
        );
        if (CollectionUtils.isEmpty(questions)) {
            throw new BusinessException("试卷数据异常，请联系管理员");
        }
        Map<Long, List<ExamRecordQuestionOption>> optionMap = listOptionSnapshotMap(
                questions.stream().map(ExamRecordQuestion::getId).toList()
        );

        ExamResultVO result = new ExamResultVO();
        result.setRecordId(record.getId());
        result.setExamId(record.getExamId());
        result.setExamName(exam.getExamName());
        result.setStatus(record.getStatus());
        result.setTotalScore(record.getTotalScore());
        result.setPassScore(exam.getPassScore());
        result.setPassed(record.getTotalScore() != null
                && record.getTotalScore().compareTo(exam.getPassScore()) >= 0);
        result.setSubmitTime(record.getSubmitTime());
        List<ExamResultQuestionVO> resultQuestions = questions.stream()
                .map(question -> toExamResultQuestionVO(
                        question,
                        optionMap.getOrDefault(question.getId(), List.of())
                ))
                .toList();
        result.setQuestionResults(resultQuestions);
        result.setQuestions(resultQuestions);
        return result;
    }

    private ExamRecord validateRecordForResult(Long recordId, Long studentId) {
        if (recordId == null) {
            throw new BusinessException("考试记录不存在");
        }
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("考试记录不存在");
        }
        if (!studentId.equals(record.getStudentId())) {
            throw new BusinessException("无权限访问该考试记录");
        }
        if (ExamRecordStatusEnum.DOING.name().equals(record.getStatus())) {
            throw new BusinessException("考试未提交，不能查看结果");
        }
        if (!ExamRecordStatusEnum.SUBMITTED.name().equals(record.getStatus())
                && !ExamRecordStatusEnum.AUTO_SUBMITTED.name().equals(record.getStatus())) {
            throw new BusinessException("考试未提交，不能查看结果");
        }
        return record;
    }

    private ExamRecord validateRecordForSubmit(Long recordId, Long studentId) {
        if (recordId == null) {
            throw new BusinessException("考试记录不存在");
        }
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("考试记录不存在");
        }
        if (!studentId.equals(record.getStudentId())) {
            throw new BusinessException("无权限访问该考试记录");
        }
        if (!ExamRecordStatusEnum.DOING.name().equals(record.getStatus())) {
            throw new BusinessException("考试已提交，不能重复提交");
        }
        return record;
    }

    private boolean judgeQuestion(ExamRecordQuestion question) {
        String questionType = question.getQuestionType();
        return switch (QuestionTypeEnum.valueOf(questionType)) {
            case SINGLE, JUDGE -> equalsAnswer(question.getStudentAnswer(), question.getStandardAnswer());
            case MULTIPLE -> equalsMultipleAnswer(question.getStudentAnswer(), question.getStandardAnswer());
            case FILL -> equalsTrimmedAnswer(question.getStudentAnswer(), question.getStandardAnswer());
        };
    }

    private boolean equalsAnswer(String studentAnswer, String standardAnswer) {
        if (!StringUtils.hasText(studentAnswer) || !StringUtils.hasText(standardAnswer)) {
            return false;
        }
        return studentAnswer.equals(standardAnswer);
    }

    private boolean equalsTrimmedAnswer(String studentAnswer, String standardAnswer) {
        if (!StringUtils.hasText(studentAnswer) || !StringUtils.hasText(standardAnswer)) {
            return false;
        }
        return studentAnswer.trim().equals(standardAnswer.trim());
    }

    private boolean equalsMultipleAnswer(String studentAnswer, String standardAnswer) {
        if (!StringUtils.hasText(studentAnswer) || !StringUtils.hasText(standardAnswer)) {
            return false;
        }
        List<String> studentAnswers = splitAndSortAnswers(studentAnswer);
        List<String> standardAnswers = splitAndSortAnswers(standardAnswer);
        return studentAnswers.equals(standardAnswers);
    }

    private List<String> splitAndSortAnswers(String answer) {
        return Arrays.stream(answer.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private QuestionSubmitResultVO toQuestionSubmitResultVO(
            ExamRecordQuestion question,
            boolean correct,
            BigDecimal actualScore
    ) {
        QuestionSubmitResultVO vo = new QuestionSubmitResultVO();
        vo.setRecordQuestionId(question.getId());
        vo.setQuestionId(question.getQuestionId());
        vo.setQuestionType(question.getQuestionType());
        vo.setQuestionScore(question.getQuestionScore());
        vo.setStudentAnswer(question.getStudentAnswer());
        vo.setIsCorrect(correct ? 1 : 0);
        vo.setActualScore(actualScore);
        return vo;
    }

    private ExamRecord validateRecordForAnswer(Long recordId, Long studentId) {
        if (recordId == null) {
            throw new BusinessException("考试记录不存在");
        }
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("考试记录不存在");
        }
        if (!studentId.equals(record.getStudentId())) {
            throw new BusinessException("无权限访问该考试记录");
        }
        if (!ExamRecordStatusEnum.DOING.name().equals(record.getStatus())) {
            throw new BusinessException("考试已提交，不能修改答案");
        }
        return record;
    }

    private Exam validateExamCanStart(Long examId) {
        if (examId == null) {
            throw new BusinessException("考试不存在");
        }
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        if (!ExamStatusEnum.PUBLISHED.name().equals(exam.getStatus())) {
            throw new BusinessException("考试不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(exam.getStartTime())) {
            throw new BusinessException("考试未开始");
        }
        if (now.isAfter(exam.getEndTime())) {
            throw new BusinessException("考试已结束");
        }
        return exam;
    }

    private ExamRecord createRecord(Exam exam, Long studentId) {
        ExamRecord record = new ExamRecord();
        record.setExamId(exam.getId());
        record.setStudentId(studentId);
        record.setStatus(ExamRecordStatusEnum.DOING.name());
        record.setStartTime(LocalDateTime.now());
        record.setTotalScore(BigDecimal.ZERO);
        record.setCorrectCount(0);
        record.setWrongCount(0);
        record.setDelFlag(0);
        examRecordMapper.insert(record);
        return record;
    }

    private void validateRecordCanReturnPaper(ExamRecord record) {
        if (ExamRecordStatusEnum.SUBMITTED.name().equals(record.getStatus())
                || ExamRecordStatusEnum.AUTO_SUBMITTED.name().equals(record.getStatus())) {
            throw new BusinessException("该考试已提交，不能重复考试");
        }
        if (!ExamRecordStatusEnum.DOING.name().equals(record.getStatus())) {
            throw new BusinessException("考试记录状态异常");
        }
    }

    private void generatePaperSnapshot(Exam exam, ExamRecord record, List<ExamQuestionRule> rules) {
        if (CollectionUtils.isEmpty(rules)) {
            throw new BusinessException("抽题规则不能为空");
        }

        int sortNo = 1;
        for (ExamQuestionRule rule : rules) {
            List<Question> questions = drawQuestions(rule);
            for (Question question : questions) {
                ExamRecordQuestion recordQuestion = new ExamRecordQuestion();
                recordQuestion.setRecordId(record.getId());
                recordQuestion.setExamId(exam.getId());
                recordQuestion.setStudentId(record.getStudentId());
                recordQuestion.setQuestionId(question.getId());
                recordQuestion.setQuestionType(question.getQuestionType());
                recordQuestion.setQuestionTitle(question.getTitle());
                recordQuestion.setQuestionScore(rule.getScorePerQuestion());
                recordQuestion.setStandardAnswer(question.getAnswer());
                recordQuestion.setStudentAnswer(null);
                recordQuestion.setIsCorrect(null);
                recordQuestion.setActualScore(BigDecimal.ZERO);
                recordQuestion.setSortNo(sortNo++);
                recordQuestion.setDelFlag(0);
                examRecordQuestionMapper.insert(recordQuestion);

                saveOptionSnapshots(recordQuestion.getId(), question.getId());
            }
        }
    }

    private int calculateExpectedQuestionCount(List<ExamQuestionRule> rules) {
        if (CollectionUtils.isEmpty(rules)) {
            throw new BusinessException("抽题规则不能为空");
        }
        return rules.stream()
                .map(ExamQuestionRule::getQuestionCount)
                .reduce(0, Integer::sum);
    }

    private Long countRecordQuestions(Long recordId) {
        return examRecordQuestionMapper.selectCount(new LambdaQueryWrapper<ExamRecordQuestion>()
                .eq(ExamRecordQuestion::getRecordId, recordId));
    }

    private void verifyGeneratedQuestionCount(Long recordId, int expectedQuestionCount) {
        Long actualQuestionCount = countRecordQuestions(recordId);
        if (actualQuestionCount == null || actualQuestionCount != expectedQuestionCount) {
            throw new BusinessException("试卷生成异常，请重试");
        }
    }

    private void cleanupHalfRecord(Long recordId) {
        jdbcTemplate.update("""
                DELETE FROM exam_record_question_option
                WHERE record_question_id IN (
                    SELECT id FROM exam_record_question WHERE record_id = ?
                )
                """, recordId);
        jdbcTemplate.update("DELETE FROM exam_record_question WHERE record_id = ?", recordId);
        jdbcTemplate.update("DELETE FROM exam_record WHERE id = ?", recordId);
    }

    private List<Question> drawQuestions(ExamQuestionRule rule) {
        LambdaQueryWrapper<Question> countWrapper = buildQuestionRuleWrapper(rule);
        Long current = questionMapper.selectCount(countWrapper);
        if (current < rule.getQuestionCount()) {
            throw new BusinessException(getQuestionTypeName(rule.getQuestionType())
                    + "数量不足，当前 " + current + " 道，要求 " + rule.getQuestionCount() + " 道");
        }

        LambdaQueryWrapper<Question> drawWrapper = buildQuestionRuleWrapper(rule)
                .last("ORDER BY RAND() LIMIT " + rule.getQuestionCount());
        return questionMapper.selectList(drawWrapper);
    }

    private LambdaQueryWrapper<Question> buildQuestionRuleWrapper(ExamQuestionRule rule) {
        return new LambdaQueryWrapper<Question>()
                .eq(Question::getQuestionType, rule.getQuestionType())
                .eq(Question::getStatus, 1)
                .eq(StringUtils.hasText(rule.getDifficulty()), Question::getDifficulty, rule.getDifficulty());
    }

    private void saveOptionSnapshots(Long recordQuestionId, Long questionId) {
        List<QuestionOption> options = questionOptionMapper.selectList(new LambdaQueryWrapper<QuestionOption>()
                .eq(QuestionOption::getQuestionId, questionId)
                .orderByAsc(QuestionOption::getSortNo)
                .orderByAsc(QuestionOption::getId));
        for (QuestionOption option : options) {
            ExamRecordQuestionOption optionSnapshot = new ExamRecordQuestionOption();
            optionSnapshot.setRecordQuestionId(recordQuestionId);
            optionSnapshot.setOptionKey(option.getOptionKey());
            optionSnapshot.setOptionContent(option.getOptionContent());
            optionSnapshot.setSortNo(option.getSortNo());
            optionSnapshot.setDelFlag(0);
            examRecordQuestionOptionMapper.insert(optionSnapshot);
        }
    }

    private ExamPaperVO buildPaper(Exam exam, ExamRecord record) {
        List<ExamRecordQuestion> recordQuestions = examRecordQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestion>()
                        .eq(ExamRecordQuestion::getRecordId, record.getId())
                        .orderByAsc(ExamRecordQuestion::getSortNo)
                        .orderByAsc(ExamRecordQuestion::getId)
        );
        Map<Long, List<ExamRecordQuestionOption>> optionMap = listOptionSnapshotMap(
                recordQuestions.stream().map(ExamRecordQuestion::getId).toList()
        );

        LocalDateTime deadlineTime = calculateDeadlineTime(exam, record);
        ExamPaperVO vo = new ExamPaperVO();
        vo.setRecordId(record.getId());
        vo.setExamId(exam.getId());
        vo.setExamName(exam.getExamName());
        vo.setStartTime(record.getStartTime());
        vo.setDeadlineTime(deadlineTime);
        vo.setRemainSeconds(calculateRemainSeconds(deadlineTime));
        vo.setQuestions(recordQuestions.stream()
                .map(recordQuestion -> toPaperQuestionVO(
                        recordQuestion,
                        optionMap.getOrDefault(recordQuestion.getId(), List.of())
                ))
                .toList());
        return vo;
    }

    private Map<Long, List<ExamRecordQuestionOption>> listOptionSnapshotMap(List<Long> recordQuestionIds) {
        if (CollectionUtils.isEmpty(recordQuestionIds)) {
            return new HashMap<>();
        }
        List<ExamRecordQuestionOption> options = examRecordQuestionOptionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestionOption>()
                        .in(ExamRecordQuestionOption::getRecordQuestionId, recordQuestionIds)
                        .orderByAsc(ExamRecordQuestionOption::getSortNo)
                        .orderByAsc(ExamRecordQuestionOption::getId)
        );
        return options.stream().collect(Collectors.groupingBy(ExamRecordQuestionOption::getRecordQuestionId));
    }

    private Map<Long, ExamRecordQuestion> listRecordQuestionMap(Long recordId) {
        List<ExamRecordQuestion> questions = examRecordQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestion>()
                        .eq(ExamRecordQuestion::getRecordId, recordId)
        );
        return questions.stream().collect(Collectors.toMap(ExamRecordQuestion::getId, question -> question));
    }

    private String normalizeStudentAnswer(ExamRecordQuestion recordQuestion, String studentAnswer) {
        if (!StringUtils.hasText(studentAnswer)) {
            return null;
        }
        return switch (QuestionTypeEnum.valueOf(recordQuestion.getQuestionType())) {
            case SINGLE -> normalizeSingleAnswer(recordQuestion.getId(), studentAnswer);
            case MULTIPLE -> normalizeMultipleAnswer(recordQuestion.getId(), studentAnswer);
            case JUDGE -> normalizeJudgeAnswer(studentAnswer);
            case FILL -> studentAnswer.trim();
        };
    }

    private String normalizeSingleAnswer(Long recordQuestionId, String studentAnswer) {
        String answer = studentAnswer.trim().toUpperCase(Locale.ROOT);
        if (!listOptionKeys(recordQuestionId).contains(answer)) {
            throw new BusinessException("答案选项不存在");
        }
        return answer;
    }

    private String normalizeMultipleAnswer(Long recordQuestionId, String studentAnswer) {
        Set<String> optionKeys = listOptionKeys(recordQuestionId);
        Set<String> uniqueAnswers = new HashSet<>();
        List<String> answers = new ArrayList<>();
        for (String part : studentAnswer.split(",")) {
            String answer = part.trim().toUpperCase(Locale.ROOT);
            if (!StringUtils.hasText(answer) || !optionKeys.contains(answer)) {
                throw new BusinessException("答案选项不存在");
            }
            if (uniqueAnswers.add(answer)) {
                answers.add(answer);
            }
        }
        return String.join(",", answers);
    }

    private String normalizeJudgeAnswer(String studentAnswer) {
        String answer = studentAnswer.trim().toUpperCase(Locale.ROOT);
        if (!"TRUE".equals(answer) && !"FALSE".equals(answer)) {
            throw new BusinessException("判断题答案只能是 TRUE 或 FALSE");
        }
        return answer;
    }

    private Set<String> listOptionKeys(Long recordQuestionId) {
        List<ExamRecordQuestionOption> options = examRecordQuestionOptionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestionOption>()
                        .eq(ExamRecordQuestionOption::getRecordQuestionId, recordQuestionId)
        );
        return options.stream()
                .map(ExamRecordQuestionOption::getOptionKey)
                .collect(Collectors.toSet());
    }

    private ExamPaperQuestionVO toPaperQuestionVO(
            ExamRecordQuestion recordQuestion,
            List<ExamRecordQuestionOption> options
    ) {
        ExamPaperQuestionVO vo = new ExamPaperQuestionVO();
        vo.setRecordQuestionId(recordQuestion.getId());
        vo.setQuestionId(recordQuestion.getQuestionId());
        vo.setQuestionType(recordQuestion.getQuestionType());
        vo.setQuestionTitle(recordQuestion.getQuestionTitle());
        vo.setQuestionScore(recordQuestion.getQuestionScore());
        vo.setStudentAnswer(recordQuestion.getStudentAnswer());
        vo.setSortNo(recordQuestion.getSortNo());
        vo.setOptions(options.stream().map(this::toPaperOptionVO).toList());
        return vo;
    }

    private ExamPaperOptionVO toPaperOptionVO(ExamRecordQuestionOption option) {
        ExamPaperOptionVO vo = new ExamPaperOptionVO();
        vo.setOptionKey(option.getOptionKey());
        vo.setOptionContent(option.getOptionContent());
        vo.setSortNo(option.getSortNo());
        return vo;
    }

    private ExamResultQuestionVO toExamResultQuestionVO(
            ExamRecordQuestion question,
            List<ExamRecordQuestionOption> options
    ) {
        ExamResultQuestionVO vo = new ExamResultQuestionVO();
        vo.setRecordQuestionId(question.getId());
        vo.setQuestionId(question.getQuestionId());
        vo.setQuestionType(question.getQuestionType());
        vo.setQuestionTitle(question.getQuestionTitle());
        vo.setQuestionScore(question.getQuestionScore());
        vo.setStudentAnswer(question.getStudentAnswer());
        vo.setStandardAnswer(question.getStandardAnswer());
        vo.setIsCorrect(question.getIsCorrect());
        vo.setActualScore(question.getActualScore());
        vo.setSortNo(question.getSortNo());
        vo.setAnalysis(null);
        vo.setOptions(options.stream().map(this::toExamResultOptionVO).toList());
        return vo;
    }

    private ExamResultOptionVO toExamResultOptionVO(ExamRecordQuestionOption option) {
        ExamResultOptionVO vo = new ExamResultOptionVO();
        vo.setOptionKey(option.getOptionKey());
        vo.setOptionContent(option.getOptionContent());
        vo.setSortNo(option.getSortNo());
        return vo;
    }

    private LocalDateTime calculateDeadlineTime(Exam exam, ExamRecord record) {
        LocalDateTime personalDeadline = record.getStartTime().plusMinutes(exam.getDurationMinutes());
        return personalDeadline.isBefore(exam.getEndTime()) ? personalDeadline : exam.getEndTime();
    }

    private long calculateRemainSeconds(LocalDateTime deadlineTime) {
        long seconds = Duration.between(LocalDateTime.now(), deadlineTime).getSeconds();
        return Math.max(seconds, 0L);
    }

    private ExamRecord findRecord(Long examId, Long studentId) {
        return examRecordMapper.selectOne(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getExamId, examId)
                .eq(ExamRecord::getStudentId, studentId)
                .last("LIMIT 1"));
    }

    private List<ExamQuestionRule> listRules(Long examId) {
        return examQuestionRuleMapper.selectList(new LambdaQueryWrapper<ExamQuestionRule>()
                .eq(ExamQuestionRule::getExamId, examId)
                .orderByAsc(ExamQuestionRule::getId));
    }

    private String getQuestionTypeName(String questionType) {
        return switch (QuestionTypeEnum.valueOf(questionType)) {
            case SINGLE -> "单选题";
            case MULTIPLE -> "多选题";
            case JUDGE -> "判断题";
            case FILL -> "填空题";
        };
    }
}
