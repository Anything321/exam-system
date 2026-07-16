package com.example.examsystembackend.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.examsystembackend.common.context.UserContext;
import com.example.examsystembackend.common.enums.ExamStatusEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.exam.dto.StudentExamQueryDTO;
import com.example.examsystembackend.exam.entity.Exam;
import com.example.examsystembackend.exam.entity.ExamQuestionRule;
import com.example.examsystembackend.exam.mapper.ExamMapper;
import com.example.examsystembackend.exam.mapper.ExamQuestionRuleMapper;
import com.example.examsystembackend.exam.service.StudentExamService;
import com.example.examsystembackend.exam.vo.StudentExamRuleVO;
import com.example.examsystembackend.exam.vo.StudentExamVO;
import com.example.examsystembackend.record.entity.ExamRecord;
import com.example.examsystembackend.record.mapper.ExamRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StudentExamServiceImpl implements StudentExamService {

    private static final String NOT_START = "NOT_START";
    private static final String IN_PROGRESS = "IN_PROGRESS";
    private static final String ENDED = "ENDED";
    private static final String EXAM_NOT_START = "EXAM_NOT_START";
    private static final String EXAM_ENDED = "EXAM_ENDED";
    private static final String NOT_STARTED = "NOT_STARTED";

    private final ExamMapper examMapper;
    private final ExamQuestionRuleMapper examQuestionRuleMapper;
    private final ExamRecordMapper examRecordMapper;

    public StudentExamServiceImpl(
            ExamMapper examMapper,
            ExamQuestionRuleMapper examQuestionRuleMapper,
            ExamRecordMapper examRecordMapper
    ) {
        this.examMapper = examMapper;
        this.examQuestionRuleMapper = examQuestionRuleMapper;
        this.examRecordMapper = examRecordMapper;
    }

    @Override
    public PageResult<StudentExamVO> pageExams(StudentExamQueryDTO queryDTO) {
        // 学生端只展示已发布考试，并结合当前学生的考试记录计算作答状态。
        normalizePage(queryDTO);
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<Exam>()
                .eq(Exam::getStatus, ExamStatusEnum.PUBLISHED.name())
                .like(StringUtils.hasText(queryDTO.getExamName()), Exam::getExamName, queryDTO.getExamName())
                .orderByDesc(Exam::getCreateTime);

        IPage<Exam> page = examMapper.selectPage(new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()), wrapper);
        List<Exam> exams = page.getRecords();
        if (CollectionUtils.isEmpty(exams)) {
            return PageResult.of(List.of(), page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
        }

        List<Long> examIds = exams.stream().map(Exam::getId).toList();
        Map<Long, List<ExamQuestionRule>> ruleMap = listRulesByExamIds(examIds);
        Map<Long, ExamRecord> recordMap = listCurrentStudentRecordMap(examIds);
        LocalDateTime now = LocalDateTime.now();

        List<StudentExamVO> records = exams.stream()
                .map(exam -> toStudentExamVO(
                        exam,
                        ruleMap.getOrDefault(exam.getId(), List.of()),
                        recordMap.get(exam.getId()),
                        now
                ))
                .toList();
        return PageResult.of(records, page.getTotal(), queryDTO.getPageNum(), queryDTO.getPageSize());
    }

    @Override
    public StudentExamVO getExam(Long id) {
        if (id == null) {
            throw new BusinessException("考试不存在");
        }
        Exam exam = examMapper.selectOne(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getId, id)
                .eq(Exam::getStatus, ExamStatusEnum.PUBLISHED.name())
                .last("LIMIT 1"));
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }

        ExamRecord record = findCurrentStudentRecord(id);
        return toStudentExamVO(exam, listRulesByExamId(id), record, LocalDateTime.now());
    }

    private StudentExamVO toStudentExamVO(
            Exam exam,
            List<ExamQuestionRule> rules,
            ExamRecord record,
            LocalDateTime now
    ) {
        String examTimeStatus = calculateExamTimeStatus(exam, now);
        StudentExamVO vo = new StudentExamVO();
        vo.setExamId(exam.getId());
        vo.setExamName(exam.getExamName());
        vo.setDescription(exam.getDescription());
        vo.setStartTime(exam.getStartTime());
        vo.setEndTime(exam.getEndTime());
        vo.setDurationMinutes(exam.getDurationMinutes());
        vo.setTotalScore(exam.getTotalScore());
        vo.setPassScore(exam.getPassScore());
        vo.setStatus(exam.getStatus());
        vo.setExamTimeStatus(examTimeStatus);
        vo.setStudentRecordStatus(calculateStudentRecordStatus(examTimeStatus, record));
        vo.setRecordId(record == null ? null : record.getId());
        vo.setRules(rules.stream().map(this::toStudentExamRuleVO).toList());
        vo.setCreateTime(exam.getCreateTime());
        return vo;
    }

    private StudentExamRuleVO toStudentExamRuleVO(ExamQuestionRule rule) {
        StudentExamRuleVO vo = new StudentExamRuleVO();
        vo.setQuestionType(rule.getQuestionType());
        vo.setQuestionCount(rule.getQuestionCount());
        vo.setScorePerQuestion(rule.getScorePerQuestion());
        vo.setDifficulty(rule.getDifficulty());
        return vo;
    }

    private String calculateExamTimeStatus(Exam exam, LocalDateTime now) {
        if (now.isBefore(exam.getStartTime())) {
            return NOT_START;
        }
        if (!now.isAfter(exam.getEndTime())) {
            return IN_PROGRESS;
        }
        return ENDED;
    }

    private String calculateStudentRecordStatus(String examTimeStatus, ExamRecord record) {
        if (NOT_START.equals(examTimeStatus)) {
            return EXAM_NOT_START;
        }
        if (record == null) {
            return ENDED.equals(examTimeStatus) ? EXAM_ENDED : NOT_STARTED;
        }
        return record.getStatus();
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

    private Map<Long, ExamRecord> listCurrentStudentRecordMap(List<Long> examIds) {
        Long studentId = UserContext.getUserId();
        if (studentId == null || CollectionUtils.isEmpty(examIds)) {
            return new HashMap<>();
        }
        List<ExamRecord> records = examRecordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getStudentId, studentId)
                .in(ExamRecord::getExamId, examIds));
        return records.stream().collect(Collectors.toMap(ExamRecord::getExamId, record -> record, (left, right) -> left));
    }

    private ExamRecord findCurrentStudentRecord(Long examId) {
        Long studentId = UserContext.getUserId();
        if (studentId == null) {
            return null;
        }
        return examRecordMapper.selectOne(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getStudentId, studentId)
                .eq(ExamRecord::getExamId, examId)
                .last("LIMIT 1"));
    }

    private void normalizePage(StudentExamQueryDTO queryDTO) {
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
}
