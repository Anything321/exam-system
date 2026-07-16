package com.example.examsystembackend.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.examsystembackend.common.context.UserContext;
import com.example.examsystembackend.common.enums.ExamStatusEnum;
import com.example.examsystembackend.common.enums.QuestionDifficultyEnum;
import com.example.examsystembackend.common.enums.QuestionTypeEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.exam.dto.ExamCreateDTO;
import com.example.examsystembackend.exam.dto.ExamQueryDTO;
import com.example.examsystembackend.exam.dto.ExamRuleDTO;
import com.example.examsystembackend.exam.dto.ExamUpdateDTO;
import com.example.examsystembackend.exam.entity.Exam;
import com.example.examsystembackend.exam.entity.ExamQuestionRule;
import com.example.examsystembackend.exam.mapper.ExamMapper;
import com.example.examsystembackend.exam.mapper.ExamQuestionRuleMapper;
import com.example.examsystembackend.exam.service.ExamService;
import com.example.examsystembackend.exam.vo.ExamRuleVO;
import com.example.examsystembackend.exam.vo.ExamVO;
import com.example.examsystembackend.question.entity.Question;
import com.example.examsystembackend.question.mapper.QuestionMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ExamServiceImpl implements ExamService {

    private final ExamMapper examMapper;
    private final ExamQuestionRuleMapper examQuestionRuleMapper;
    private final QuestionMapper questionMapper;

    public ExamServiceImpl(
            ExamMapper examMapper,
            ExamQuestionRuleMapper examQuestionRuleMapper,
            QuestionMapper questionMapper
    ) {
        this.examMapper = examMapper;
        this.examQuestionRuleMapper = examQuestionRuleMapper;
        this.questionMapper = questionMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createExam(ExamCreateDTO createDTO) {
        List<RulePayload> rules = validateExamConfig(
                createDTO.getStartTime(),
                createDTO.getEndTime(),
                createDTO.getDurationMinutes(),
                createDTO.getPassScore(),
                createDTO.getRules()
        );

        Exam exam = new Exam();
        exam.setExamName(createDTO.getExamName().trim());
        exam.setDescription(createDTO.getDescription());
        exam.setStartTime(createDTO.getStartTime());
        exam.setEndTime(createDTO.getEndTime());
        exam.setDurationMinutes(createDTO.getDurationMinutes());
        exam.setTotalScore(calculateTotalScore(rules));
        exam.setPassScore(createDTO.getPassScore());
        exam.setStatus(ExamStatusEnum.DRAFT.name());
        exam.setCreateUserId(UserContext.getUserId());
        exam.setDelFlag(0);
        examMapper.insert(exam);

        saveRules(exam.getId(), rules);
        return exam.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateExam(Long id, ExamUpdateDTO updateDTO) {
        Exam oldExam = getExistingExam(id);
        if (!ExamStatusEnum.DRAFT.name().equals(oldExam.getStatus())) {
            throw new BusinessException("只有草稿考试可以修改");
        }
        List<RulePayload> rules = validateExamConfig(
                updateDTO.getStartTime(),
                updateDTO.getEndTime(),
                updateDTO.getDurationMinutes(),
                updateDTO.getPassScore(),
                updateDTO.getRules()
        );

        Exam exam = new Exam();
        exam.setId(id);
        exam.setExamName(updateDTO.getExamName().trim());
        exam.setDescription(updateDTO.getDescription());
        exam.setStartTime(updateDTO.getStartTime());
        exam.setEndTime(updateDTO.getEndTime());
        exam.setDurationMinutes(updateDTO.getDurationMinutes());
        exam.setTotalScore(calculateTotalScore(rules));
        exam.setPassScore(updateDTO.getPassScore());
        examMapper.updateById(exam);

        examQuestionRuleMapper.delete(new LambdaQueryWrapper<ExamQuestionRule>()
                .eq(ExamQuestionRule::getExamId, id));
        saveRules(id, rules);
    }

    @Override
    public ExamVO getExam(Long id) {
        Exam exam = getExistingExam(id);
        return toExamVO(exam, listRulesByExamId(id));
    }

    @Override
    public PageResult<ExamVO> pageExams(ExamQueryDTO queryDTO) {
        normalizePage(queryDTO);
        String status = normalizeStatus(queryDTO.getStatus());
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<Exam>()
                .like(StringUtils.hasText(queryDTO.getExamName()), Exam::getExamName, queryDTO.getExamName())
                .eq(status != null, Exam::getStatus, status)
                .ge(queryDTO.getStartTimeFrom() != null, Exam::getStartTime, queryDTO.getStartTimeFrom())
                .le(queryDTO.getStartTimeTo() != null, Exam::getStartTime, queryDTO.getStartTimeTo())
                .orderByDesc(Exam::getCreateTime);

        IPage<Exam> page = examMapper.selectPage(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        List<Exam> exams = page.getRecords();
        if (CollectionUtils.isEmpty(exams)) {
            return PageResult.of(List.of(), page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
        }

        Map<Long, List<ExamQuestionRule>> ruleMap = listRulesByExamIds(
                exams.stream().map(Exam::getId).toList()
        );
        List<ExamVO> records = exams.stream()
                .map(exam -> toExamVO(exam, ruleMap.getOrDefault(exam.getId(), List.of())))
                .toList();
        return PageResult.of(records, page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishExam(Long id) {
        // 发布前重新校验考试配置和题库数量，保证学生开始考试时能按规则抽到题。
        Exam exam = getExistingExam(id);
        if (!ExamStatusEnum.DRAFT.name().equals(exam.getStatus())) {
            throw new BusinessException("只有草稿考试可以发布");
        }
        List<ExamQuestionRule> rules = listRulesByExamId(id);
        validateExistingExamConfig(exam, rules);
        validateQuestionEnough(rules);

        Exam update = new Exam();
        update.setId(id);
        update.setStatus(ExamStatusEnum.PUBLISHED.name());
        examMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishExam(Long id) {
        Exam exam = getExistingExam(id);
        if (ExamStatusEnum.FINISHED.name().equals(exam.getStatus())) {
            return;
        }
        if (ExamStatusEnum.DRAFT.name().equals(exam.getStatus())) {
            throw new BusinessException("草稿考试不能结束");
        }
        if (!ExamStatusEnum.PUBLISHED.name().equals(exam.getStatus())) {
            throw new BusinessException("考试状态不允许结束");
        }

        Exam update = new Exam();
        update.setId(id);
        update.setStatus(ExamStatusEnum.FINISHED.name());
        examMapper.updateById(update);
    }

    private List<RulePayload> validateExamConfig(
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer durationMinutes,
            BigDecimal passScore,
            List<ExamRuleDTO> rules
    ) {
        if (startTime == null) {
            throw new BusinessException("开始时间不能为空");
        }
        if (endTime == null) {
            throw new BusinessException("结束时间不能为空");
        }
        if (!startTime.isBefore(endTime)) {
            throw new BusinessException("开始时间必须小于结束时间");
        }
        if (durationMinutes == null || durationMinutes <= 0) {
            throw new BusinessException("考试时长必须大于0");
        }
        if (passScore == null || passScore.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("及格分不能小于0");
        }
        if (CollectionUtils.isEmpty(rules)) {
            throw new BusinessException("抽题规则不能为空");
        }
        return rules.stream().map(this::validateRule).toList();
    }

    private RulePayload validateRule(ExamRuleDTO rule) {
        if (rule == null) {
            throw new BusinessException("抽题规则不能为空");
        }
        String questionType = validateQuestionType(rule.getQuestionType());
        if (rule.getQuestionCount() == null || rule.getQuestionCount() <= 0) {
            throw new BusinessException("抽题数量必须大于0");
        }
        if (rule.getScorePerQuestion() == null || rule.getScorePerQuestion().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("每题分数必须大于0");
        }
        String difficulty = null;
        if (StringUtils.hasText(rule.getDifficulty())) {
            difficulty = validateDifficulty(rule.getDifficulty());
        }
        return new RulePayload(questionType, rule.getQuestionCount(), rule.getScorePerQuestion(), difficulty);
    }

    private void validateExistingExamConfig(Exam exam, List<ExamQuestionRule> rules) {
        validateExamTimeAndScore(exam);
        if (CollectionUtils.isEmpty(rules)) {
            throw new BusinessException("抽题规则不能为空");
        }
        for (ExamQuestionRule rule : rules) {
            validateQuestionType(rule.getQuestionType());
            if (rule.getQuestionCount() == null || rule.getQuestionCount() <= 0) {
                throw new BusinessException("抽题数量必须大于0");
            }
            if (rule.getScorePerQuestion() == null || rule.getScorePerQuestion().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("每题分数必须大于0");
            }
            if (StringUtils.hasText(rule.getDifficulty())) {
                validateDifficulty(rule.getDifficulty());
            }
        }
    }

    private void validateExamTimeAndScore(Exam exam) {
        if (exam.getStartTime() == null || exam.getEndTime() == null || !exam.getStartTime().isBefore(exam.getEndTime())) {
            throw new BusinessException("考试时间配置不正确");
        }
        if (exam.getDurationMinutes() == null || exam.getDurationMinutes() <= 0) {
            throw new BusinessException("考试时长必须大于0");
        }
        if (exam.getPassScore() == null || exam.getPassScore().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("及格分不能小于0");
        }
    }

    private void validateQuestionEnough(List<ExamQuestionRule> rules) {
        for (ExamQuestionRule rule : rules) {
            LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                    .eq(Question::getQuestionType, rule.getQuestionType())
                    .eq(Question::getStatus, 1)
                    .eq(StringUtils.hasText(rule.getDifficulty()), Question::getDifficulty, rule.getDifficulty());
            Long current = questionMapper.selectCount(wrapper);
            if (current < rule.getQuestionCount()) {
                throw new BusinessException(getQuestionTypeName(rule.getQuestionType())
                        + "数量不足，当前 " + current + " 道，要求 " + rule.getQuestionCount() + " 道");
            }
        }
    }

    private BigDecimal calculateTotalScore(List<RulePayload> rules) {
        return rules.stream()
                .map(rule -> rule.scorePerQuestion().multiply(BigDecimal.valueOf(rule.questionCount())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void saveRules(Long examId, List<RulePayload> rules) {
        for (RulePayload payload : rules) {
            ExamQuestionRule rule = new ExamQuestionRule();
            rule.setExamId(examId);
            rule.setQuestionType(payload.questionType());
            rule.setQuestionCount(payload.questionCount());
            rule.setScorePerQuestion(payload.scorePerQuestion());
            rule.setDifficulty(payload.difficulty());
            rule.setDelFlag(0);
            examQuestionRuleMapper.insert(rule);
        }
    }

    private Exam getExistingExam(Long id) {
        if (id == null) {
            throw new BusinessException("考试不存在");
        }
        Exam exam = examMapper.selectById(id);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        return exam;
    }

    private List<ExamQuestionRule> listRulesByExamId(Long examId) {
        return examQuestionRuleMapper.selectList(new LambdaQueryWrapper<ExamQuestionRule>()
                .eq(ExamQuestionRule::getExamId, examId)
                .orderByAsc(ExamQuestionRule::getId));
    }

    private Map<Long, List<ExamQuestionRule>> listRulesByExamIds(List<Long> examIds) {
        if (CollectionUtils.isEmpty(examIds)) {
            return new HashMap<>();
        }
        List<ExamQuestionRule> rules = examQuestionRuleMapper.selectList(new LambdaQueryWrapper<ExamQuestionRule>()
                .in(ExamQuestionRule::getExamId, examIds)
                .orderByAsc(ExamQuestionRule::getId));
        return rules.stream().collect(Collectors.groupingBy(ExamQuestionRule::getExamId));
    }

    private ExamVO toExamVO(Exam exam, List<ExamQuestionRule> rules) {
        ExamVO vo = new ExamVO();
        BeanUtils.copyProperties(exam, vo);
        vo.setRules(rules.stream().map(this::toExamRuleVO).toList());
        return vo;
    }

    private ExamRuleVO toExamRuleVO(ExamQuestionRule rule) {
        ExamRuleVO vo = new ExamRuleVO();
        BeanUtils.copyProperties(rule, vo);
        return vo;
    }

    private String validateQuestionType(String questionType) {
        String normalized = normalizeEnumValue(questionType);
        if (normalized == null) {
            throw new BusinessException("题型不合法");
        }
        try {
            QuestionTypeEnum.valueOf(normalized);
            return normalized;
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("题型不合法");
        }
    }

    private String validateDifficulty(String difficulty) {
        String normalized = normalizeEnumValue(difficulty);
        if (normalized == null) {
            throw new BusinessException("难度不合法");
        }
        try {
            QuestionDifficultyEnum.valueOf(normalized);
            return normalized;
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("难度不合法");
        }
    }

    private String normalizeStatus(String status) {
        String normalized = normalizeEnumValue(status);
        if (normalized == null) {
            return null;
        }
        try {
            ExamStatusEnum.valueOf(normalized);
            return normalized;
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("考试状态不合法");
        }
    }

    private String normalizeEnumValue(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String getQuestionTypeName(String questionType) {
        return switch (QuestionTypeEnum.valueOf(questionType)) {
            case SINGLE -> "单选题";
            case MULTIPLE -> "多选题";
            case JUDGE -> "判断题";
            case FILL -> "填空题";
        };
    }

    private void normalizePage(ExamQueryDTO queryDTO) {
        if (queryDTO.getPageNum() == null || queryDTO.getPageNum() < 1) {
            queryDTO.setPageNum(1L);
        }
        if (queryDTO.getPageSize() == null || queryDTO.getPageSize() < 1) {
            queryDTO.setPageSize(10L);
        }
        if (queryDTO.getPageSize() > 100) {
            queryDTO.setPageSize(100L);
        }
    }

    private record RulePayload(
            String questionType,
            Integer questionCount,
            BigDecimal scorePerQuestion,
            String difficulty
    ) {
    }
}
