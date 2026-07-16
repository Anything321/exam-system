package com.example.examsystembackend.question.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.examsystembackend.common.context.UserContext;
import com.example.examsystembackend.common.enums.QuestionDifficultyEnum;
import com.example.examsystembackend.common.enums.QuestionTypeEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.question.dto.QuestionCreateDTO;
import com.example.examsystembackend.question.dto.QuestionOptionDTO;
import com.example.examsystembackend.question.dto.QuestionQueryDTO;
import com.example.examsystembackend.question.dto.QuestionUpdateDTO;
import com.example.examsystembackend.question.dto.StudentQuestionQueryDTO;
import com.example.examsystembackend.question.entity.Question;
import com.example.examsystembackend.question.entity.QuestionOption;
import com.example.examsystembackend.question.mapper.QuestionMapper;
import com.example.examsystembackend.question.mapper.QuestionOptionMapper;
import com.example.examsystembackend.question.service.QuestionService;
import com.example.examsystembackend.question.vo.QuestionOptionVO;
import com.example.examsystembackend.question.vo.QuestionVO;
import com.example.examsystembackend.question.vo.StudentQuestionOptionVO;
import com.example.examsystembackend.question.vo.StudentQuestionVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class QuestionServiceImpl implements QuestionService {

    private static final String TRUE = "TRUE";
    private static final String FALSE = "FALSE";

    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;

    public QuestionServiceImpl(QuestionMapper questionMapper, QuestionOptionMapper questionOptionMapper) {
        this.questionMapper = questionMapper;
        this.questionOptionMapper = questionOptionMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createQuestion(QuestionCreateDTO createDTO) {
        // 题目主表和选项表必须一起写入，任一失败都回滚，避免半成品题目。
        QuestionPayload payload = normalizeAndValidate(
                createDTO.getQuestionType(),
                createDTO.getDifficulty(),
                createDTO.getAnswer(),
                createDTO.getStatus(),
                createDTO.getOptions()
        );

        Question question = new Question();
        question.setTitle(createDTO.getTitle());
        question.setQuestionType(payload.questionType());
        question.setDifficulty(payload.difficulty());
        question.setScore(createDTO.getScore());
        question.setAnswer(payload.answer());
        question.setAnalysis(createDTO.getAnalysis());
        question.setStatus(createDTO.getStatus());
        question.setCreateUserId(UserContext.getUserId());
        question.setDelFlag(0);
        questionMapper.insert(question);

        saveOptions(question.getId(), payload.options());
        return question.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuestion(Long id, QuestionUpdateDTO updateDTO) {
        Question oldQuestion = getExistingQuestion(id);
        QuestionPayload payload = normalizeAndValidate(
                updateDTO.getQuestionType(),
                updateDTO.getDifficulty(),
                updateDTO.getAnswer(),
                updateDTO.getStatus(),
                updateDTO.getOptions()
        );

        Question question = new Question();
        question.setId(oldQuestion.getId());
        question.setTitle(updateDTO.getTitle());
        question.setQuestionType(payload.questionType());
        question.setDifficulty(payload.difficulty());
        question.setScore(updateDTO.getScore());
        question.setAnswer(payload.answer());
        question.setAnalysis(updateDTO.getAnalysis());
        question.setStatus(updateDTO.getStatus());
        questionMapper.updateById(question);

        questionOptionMapper.delete(new LambdaQueryWrapper<QuestionOption>()
                .eq(QuestionOption::getQuestionId, id));
        saveOptions(id, payload.options());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestion(Long id) {
        getExistingQuestion(id);
        questionMapper.deleteById(id);
        questionOptionMapper.delete(new LambdaQueryWrapper<QuestionOption>()
                .eq(QuestionOption::getQuestionId, id));
    }

    @Override
    public QuestionVO getQuestion(Long id) {
        Question question = getExistingQuestion(id);
        List<QuestionOption> options = listOptionsByQuestionId(id);
        return toQuestionVO(question, options);
    }

    @Override
    public PageResult<QuestionVO> pageQuestions(QuestionQueryDTO queryDTO) {
        normalizePage(queryDTO);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .eq(StringUtils.hasText(queryDTO.getQuestionType()), Question::getQuestionType, normalizeEnumValue(queryDTO.getQuestionType()))
                .eq(StringUtils.hasText(queryDTO.getDifficulty()), Question::getDifficulty, normalizeEnumValue(queryDTO.getDifficulty()))
                .eq(queryDTO.getStatus() != null, Question::getStatus, queryDTO.getStatus())
                .like(StringUtils.hasText(queryDTO.getKeyword()), Question::getTitle, queryDTO.getKeyword())
                .orderByDesc(Question::getCreateTime);

        IPage<Question> page = questionMapper.selectPage(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        List<Question> questions = page.getRecords();
        if (CollectionUtils.isEmpty(questions)) {
            return PageResult.of(List.of(), page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
        }

        Map<Long, List<QuestionOption>> optionMap = listOptionsByQuestionIds(
                questions.stream().map(Question::getId).toList()
        );
        List<QuestionVO> records = questions.stream()
                .map(question -> toQuestionVO(question, optionMap.getOrDefault(question.getId(), List.of())))
                .toList();
        return PageResult.of(records, page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
    }

    @Override
    public PageResult<StudentQuestionVO> studentPage(StudentQuestionQueryDTO queryDTO) {
        normalizeStudentPage(queryDTO);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .eq(Question::getStatus, 1)
                .eq(StringUtils.hasText(queryDTO.getQuestionType()), Question::getQuestionType, normalizeEnumValue(queryDTO.getQuestionType()))
                .eq(StringUtils.hasText(queryDTO.getDifficulty()), Question::getDifficulty, normalizeEnumValue(queryDTO.getDifficulty()))
                .like(StringUtils.hasText(queryDTO.getKeyword()), Question::getTitle, queryDTO.getKeyword())
                .orderByDesc(Question::getCreateTime);

        IPage<Question> page = questionMapper.selectPage(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        List<Question> questions = page.getRecords();
        if (CollectionUtils.isEmpty(questions)) {
            return PageResult.of(List.of(), page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
        }

        Map<Long, List<QuestionOption>> optionMap = listOptionsByQuestionIds(
                questions.stream().map(Question::getId).toList()
        );
        List<StudentQuestionVO> records = questions.stream()
                .map(question -> toStudentQuestionVO(question, optionMap.getOrDefault(question.getId(), List.of())))
                .toList();
        return PageResult.of(records, page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
    }

    @Override
    public StudentQuestionVO studentDetail(Long id) {
        if (id == null) {
            throw new BusinessException("题目不存在");
        }
        Question question = questionMapper.selectOne(new LambdaQueryWrapper<Question>()
                .eq(Question::getId, id)
                .eq(Question::getStatus, 1)
                .last("LIMIT 1"));
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        return toStudentQuestionVO(question, listOptionsByQuestionId(id));
    }

    private QuestionPayload normalizeAndValidate(
            String questionType,
            String difficulty,
            String answer,
            Integer status,
            List<QuestionOptionDTO> options
    ) {
        String normalizedType = validateQuestionType(questionType);
        String normalizedDifficulty = validateDifficulty(difficulty);
        validateStatus(status);

        QuestionTypeEnum type = QuestionTypeEnum.valueOf(normalizedType);
        return switch (type) {
            case SINGLE -> validateSingle(normalizedType, normalizedDifficulty, answer, options);
            case MULTIPLE -> validateMultiple(normalizedType, normalizedDifficulty, answer, options);
            case JUDGE -> validateJudge(normalizedType, normalizedDifficulty, answer, options);
            case FILL -> validateFill(normalizedType, normalizedDifficulty, answer);
        };
    }

    private QuestionPayload validateSingle(
            String questionType,
            String difficulty,
            String answer,
            List<QuestionOptionDTO> options
    ) {
        List<QuestionOptionDTO> normalizedOptions = normalizeOptions(options, true);
        if (normalizedOptions.size() < 2) {
            throw new BusinessException("单选题至少需要2个选项");
        }
        String normalizedAnswer = normalizeRequiredAnswer(answer);
        Set<String> optionKeys = extractOptionKeys(normalizedOptions);
        if (!optionKeys.contains(normalizedAnswer)) {
            throw new BusinessException("单选题答案必须等于某一个选项标识");
        }
        return new QuestionPayload(questionType, difficulty, normalizedAnswer, normalizedOptions);
    }

    private QuestionPayload validateMultiple(
            String questionType,
            String difficulty,
            String answer,
            List<QuestionOptionDTO> options
    ) {
        List<QuestionOptionDTO> normalizedOptions = normalizeOptions(options, true);
        if (normalizedOptions.size() < 2) {
            throw new BusinessException("多选题至少需要2个选项");
        }
        Set<String> optionKeys = extractOptionKeys(normalizedOptions);
        List<String> answerKeys = splitAnswerKeys(answer);
        for (String answerKey : answerKeys) {
            if (!optionKeys.contains(answerKey)) {
                throw new BusinessException("多选题答案中的每个值都必须在选项中存在");
            }
        }
        return new QuestionPayload(questionType, difficulty, String.join(",", answerKeys), normalizedOptions);
    }

    private QuestionPayload validateJudge(
            String questionType,
            String difficulty,
            String answer,
            List<QuestionOptionDTO> options
    ) {
        String normalizedAnswer = normalizeRequiredAnswer(answer);
        if (!TRUE.equals(normalizedAnswer) && !FALSE.equals(normalizedAnswer)) {
            throw new BusinessException("判断题答案只能是 TRUE 或 FALSE");
        }

        List<QuestionOptionDTO> normalizedOptions;
        if (CollectionUtils.isEmpty(options)) {
            normalizedOptions = defaultJudgeOptions();
        } else {
            normalizedOptions = normalizeOptions(options, true);
            Set<String> optionKeys = extractOptionKeys(normalizedOptions);
            if (normalizedOptions.size() != 2 || !optionKeys.contains(TRUE) || !optionKeys.contains(FALSE)) {
                throw new BusinessException("判断题选项只能包含 TRUE 和 FALSE");
            }
        }
        return new QuestionPayload(questionType, difficulty, normalizedAnswer, normalizedOptions);
    }

    private QuestionPayload validateFill(String questionType, String difficulty, String answer) {
        return new QuestionPayload(questionType, difficulty, normalizeRequiredAnswer(answer), List.of());
    }

    private List<QuestionOptionDTO> normalizeOptions(List<QuestionOptionDTO> options, boolean required) {
        if (CollectionUtils.isEmpty(options)) {
            if (required) {
                throw new BusinessException("选项不能为空");
            }
            return List.of();
        }

        Set<String> optionKeys = new HashSet<>();
        List<QuestionOptionDTO> normalizedOptions = new ArrayList<>();
        for (QuestionOptionDTO option : options) {
            if (option == null) {
                throw new BusinessException("选项不能为空");
            }
            String optionKey = normalizeRequiredAnswer(option.getOptionKey());
            if (!StringUtils.hasText(option.getOptionContent())) {
                throw new BusinessException("选项内容不能为空");
            }
            if (!optionKeys.add(optionKey)) {
                throw new BusinessException("选项标识不能重复");
            }

            QuestionOptionDTO normalizedOption = new QuestionOptionDTO();
            normalizedOption.setOptionKey(optionKey);
            normalizedOption.setOptionContent(option.getOptionContent().trim());
            normalizedOption.setSortNo(option.getSortNo());
            normalizedOptions.add(normalizedOption);
        }
        normalizedOptions.sort(Comparator.comparing(
                QuestionOptionDTO::getSortNo,
                Comparator.nullsLast(Integer::compareTo)
        ));
        return normalizedOptions;
    }

    private Set<String> extractOptionKeys(List<QuestionOptionDTO> options) {
        return options.stream()
                .map(QuestionOptionDTO::getOptionKey)
                .collect(Collectors.toSet());
    }

    private List<String> splitAnswerKeys(String answer) {
        String normalizedAnswer = normalizeRequiredAnswer(answer);
        List<String> answerKeys = new ArrayList<>();
        Set<String> exists = new HashSet<>();
        for (String answerKey : normalizedAnswer.split(",")) {
            String key = answerKey.trim().toUpperCase(Locale.ROOT);
            if (!StringUtils.hasText(key)) {
                throw new BusinessException("多选题答案格式不正确");
            }
            if (!exists.add(key)) {
                throw new BusinessException("多选题答案不能重复");
            }
            answerKeys.add(key);
        }
        return answerKeys;
    }

    private List<QuestionOptionDTO> defaultJudgeOptions() {
        QuestionOptionDTO trueOption = new QuestionOptionDTO();
        trueOption.setOptionKey(TRUE);
        trueOption.setOptionContent("正确");
        trueOption.setSortNo(1);

        QuestionOptionDTO falseOption = new QuestionOptionDTO();
        falseOption.setOptionKey(FALSE);
        falseOption.setOptionContent("错误");
        falseOption.setSortNo(2);
        return List.of(trueOption, falseOption);
    }

    private void saveOptions(Long questionId, List<QuestionOptionDTO> options) {
        if (CollectionUtils.isEmpty(options)) {
            return;
        }
        for (QuestionOptionDTO optionDTO : options) {
            QuestionOption option = new QuestionOption();
            option.setQuestionId(questionId);
            option.setOptionKey(optionDTO.getOptionKey());
            option.setOptionContent(optionDTO.getOptionContent());
            option.setSortNo(optionDTO.getSortNo() == null ? 0 : optionDTO.getSortNo());
            option.setDelFlag(0);
            questionOptionMapper.insert(option);
        }
    }

    private Question getExistingQuestion(Long id) {
        if (id == null) {
            throw new BusinessException("题目ID不能为空");
        }
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        return question;
    }

    private List<QuestionOption> listOptionsByQuestionId(Long questionId) {
        return questionOptionMapper.selectList(new LambdaQueryWrapper<QuestionOption>()
                .eq(QuestionOption::getQuestionId, questionId)
                .orderByAsc(QuestionOption::getSortNo)
                .orderByAsc(QuestionOption::getId));
    }

    private Map<Long, List<QuestionOption>> listOptionsByQuestionIds(List<Long> questionIds) {
        if (CollectionUtils.isEmpty(questionIds)) {
            return new HashMap<>();
        }
        List<QuestionOption> options = questionOptionMapper.selectList(new LambdaQueryWrapper<QuestionOption>()
                .in(QuestionOption::getQuestionId, questionIds)
                .orderByAsc(QuestionOption::getSortNo)
                .orderByAsc(QuestionOption::getId));
        return options.stream().collect(Collectors.groupingBy(QuestionOption::getQuestionId));
    }

    private QuestionVO toQuestionVO(Question question, List<QuestionOption> options) {
        QuestionVO vo = new QuestionVO();
        BeanUtils.copyProperties(question, vo);
        vo.setOptions(options.stream()
                .map(this::toQuestionOptionVO)
                .toList());
        return vo;
    }

    private QuestionOptionVO toQuestionOptionVO(QuestionOption option) {
        QuestionOptionVO vo = new QuestionOptionVO();
        BeanUtils.copyProperties(option, vo);
        return vo;
    }

    private StudentQuestionVO toStudentQuestionVO(Question question, List<QuestionOption> options) {
        StudentQuestionVO vo = new StudentQuestionVO();
        vo.setId(question.getId());
        vo.setTitle(question.getTitle());
        vo.setQuestionType(question.getQuestionType());
        vo.setDifficulty(question.getDifficulty());
        vo.setScore(question.getScore());
        vo.setAnalysis(question.getAnalysis());
        vo.setCreateTime(question.getCreateTime());
        vo.setOptions(options.stream()
                .map(this::toStudentQuestionOptionVO)
                .toList());
        return vo;
    }

    private StudentQuestionOptionVO toStudentQuestionOptionVO(QuestionOption option) {
        StudentQuestionOptionVO vo = new StudentQuestionOptionVO();
        vo.setOptionKey(option.getOptionKey());
        vo.setOptionContent(option.getOptionContent());
        vo.setSortNo(option.getSortNo());
        return vo;
    }

    private String validateQuestionType(String questionType) {
        String normalized = normalizeEnumValue(questionType);
        try {
            QuestionTypeEnum.valueOf(normalized);
            return normalized;
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("题型不合法");
        }
    }

    private String validateDifficulty(String difficulty) {
        String normalized = normalizeEnumValue(difficulty);
        try {
            QuestionDifficultyEnum.valueOf(normalized);
            return normalized;
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("难度不合法");
        }
    }

    private void validateStatus(Integer status) {
        if (!Integer.valueOf(0).equals(status) && !Integer.valueOf(1).equals(status)) {
            throw new BusinessException("状态只能是 1 或 0");
        }
    }

    private String normalizeEnumValue(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeRequiredAnswer(String answer) {
        if (!StringUtils.hasText(answer)) {
            throw new BusinessException("标准答案不能为空");
        }
        return answer.trim().toUpperCase(Locale.ROOT);
    }

    private void normalizePage(QuestionQueryDTO queryDTO) {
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

    private void normalizeStudentPage(StudentQuestionQueryDTO queryDTO) {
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

    private record QuestionPayload(
            String questionType,
            String difficulty,
            String answer,
            List<QuestionOptionDTO> options
    ) {
    }
}
