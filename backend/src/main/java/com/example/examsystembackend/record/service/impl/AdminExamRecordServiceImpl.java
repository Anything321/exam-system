package com.example.examsystembackend.record.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.examsystembackend.common.enums.ExamRecordStatusEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.exam.entity.Exam;
import com.example.examsystembackend.exam.mapper.ExamMapper;
import com.example.examsystembackend.record.dto.AdminExamRecordQueryDTO;
import com.example.examsystembackend.record.entity.ExamRecord;
import com.example.examsystembackend.record.entity.ExamRecordQuestion;
import com.example.examsystembackend.record.entity.ExamRecordQuestionOption;
import com.example.examsystembackend.record.mapper.ExamRecordMapper;
import com.example.examsystembackend.record.mapper.ExamRecordQuestionMapper;
import com.example.examsystembackend.record.mapper.ExamRecordQuestionOptionMapper;
import com.example.examsystembackend.record.service.AdminExamRecordService;
import com.example.examsystembackend.record.vo.AdminExamRecordDetailVO;
import com.example.examsystembackend.record.vo.AdminExamRecordOptionVO;
import com.example.examsystembackend.record.vo.AdminExamRecordPageVO;
import com.example.examsystembackend.record.vo.AdminExamRecordQuestionVO;
import com.example.examsystembackend.user.entity.SysUser;
import com.example.examsystembackend.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminExamRecordServiceImpl implements AdminExamRecordService {

    private final ExamMapper examMapper;
    private final ExamRecordMapper examRecordMapper;
    private final ExamRecordQuestionMapper examRecordQuestionMapper;
    private final ExamRecordQuestionOptionMapper examRecordQuestionOptionMapper;
    private final SysUserMapper sysUserMapper;

    public AdminExamRecordServiceImpl(
            ExamMapper examMapper,
            ExamRecordMapper examRecordMapper,
            ExamRecordQuestionMapper examRecordQuestionMapper,
            ExamRecordQuestionOptionMapper examRecordQuestionOptionMapper,
            SysUserMapper sysUserMapper
    ) {
        this.examMapper = examMapper;
        this.examRecordMapper = examRecordMapper;
        this.examRecordQuestionMapper = examRecordQuestionMapper;
        this.examRecordQuestionOptionMapper = examRecordQuestionOptionMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public PageResult<AdminExamRecordPageVO> pageExamRecords(Long examId, AdminExamRecordQueryDTO queryDTO) {
        Exam exam = getExistingExam(examId);
        normalizePage(queryDTO);
        String status = normalizeStatus(queryDTO.getStatus());

        List<ExamRecord> records = examRecordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getExamId, examId)
                .eq(status != null, ExamRecord::getStatus, status));
        if (CollectionUtils.isEmpty(records)) {
            return PageResult.of(List.of(), 0L, queryDTO.getPageNum(), queryDTO.getPageSize());
        }

        Map<Long, SysUser> userMap = listUserMap(records.stream().map(ExamRecord::getStudentId).toList());
        List<AdminExamRecordPageVO> filtered = records.stream()
                .map(record -> toPageVO(record, exam, userMap.get(record.getStudentId())))
                .filter(vo -> matchStudentKeyword(vo, queryDTO.getStudentKeyword()))
                .filter(vo -> matchPassed(vo, queryDTO.getPassed()))
                .sorted(Comparator
                        .comparing(AdminExamRecordPageVO::getSubmitTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(AdminExamRecordPageVO::getStartTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        long total = filtered.size();
        int fromIndex = Math.toIntExact(Math.min((queryDTO.getPageNum() - 1) * queryDTO.getPageSize(), total));
        int toIndex = Math.toIntExact(Math.min(fromIndex + queryDTO.getPageSize(), total));
        return PageResult.of(filtered.subList(fromIndex, toIndex), total, queryDTO.getPageNum(), queryDTO.getPageSize());
    }

    @Override
    public AdminExamRecordDetailVO getRecordDetail(Long recordId) {
        // 管理端查看答卷详情时只读取快照和已保存的判分结果，不重新判分。
        if (recordId == null) {
            throw new BusinessException("考试记录不存在");
        }
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("考试记录不存在");
        }
        Exam exam = getExistingExam(record.getExamId());
        SysUser user = sysUserMapper.selectById(record.getStudentId());

        List<ExamRecordQuestion> questions = examRecordQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestion>()
                        .eq(ExamRecordQuestion::getRecordId, recordId)
                        .orderByAsc(ExamRecordQuestion::getSortNo)
                        .orderByAsc(ExamRecordQuestion::getId)
        );
        if (CollectionUtils.isEmpty(questions)) {
            throw new BusinessException("试卷数据异常，请联系管理员");
        }
        Map<Long, List<ExamRecordQuestionOption>> optionMap = listOptionMap(
                questions.stream().map(ExamRecordQuestion::getId).toList()
        );

        AdminExamRecordDetailVO vo = new AdminExamRecordDetailVO();
        fillBaseRecordFields(vo, record, exam, user);
        List<AdminExamRecordQuestionVO> resultQuestions = questions.stream()
                .map(question -> toQuestionVO(question, optionMap.getOrDefault(question.getId(), List.of())))
                .toList();
        vo.setQuestionResults(resultQuestions);
        vo.setQuestions(resultQuestions);
        return vo;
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

    private AdminExamRecordPageVO toPageVO(ExamRecord record, Exam exam, SysUser user) {
        AdminExamRecordPageVO vo = new AdminExamRecordPageVO();
        vo.setRecordId(record.getId());
        vo.setExamId(record.getExamId());
        vo.setExamName(exam.getExamName());
        vo.setStudentId(record.getStudentId());
        vo.setStudentUsername(user == null ? null : user.getUsername());
        vo.setStudentRealName(user == null ? null : user.getRealName());
        vo.setStatus(record.getStatus());
        vo.setTotalScore(record.getTotalScore());
        vo.setPassScore(exam.getPassScore());
        vo.setPassed(isPassed(record.getTotalScore(), exam.getPassScore()));
        vo.setStartTime(record.getStartTime());
        vo.setSubmitTime(record.getSubmitTime());
        return vo;
    }

    private void fillBaseRecordFields(AdminExamRecordDetailVO vo, ExamRecord record, Exam exam, SysUser user) {
        vo.setRecordId(record.getId());
        vo.setExamId(record.getExamId());
        vo.setExamName(exam.getExamName());
        vo.setStudentId(record.getStudentId());
        vo.setStudentUsername(user == null ? null : user.getUsername());
        vo.setStudentRealName(user == null ? null : user.getRealName());
        vo.setStatus(record.getStatus());
        vo.setTotalScore(record.getTotalScore());
        vo.setPassScore(exam.getPassScore());
        vo.setPassed(isPassed(record.getTotalScore(), exam.getPassScore()));
        vo.setStartTime(record.getStartTime());
        vo.setSubmitTime(record.getSubmitTime());
    }

    private AdminExamRecordQuestionVO toQuestionVO(
            ExamRecordQuestion question,
            List<ExamRecordQuestionOption> options
    ) {
        AdminExamRecordQuestionVO vo = new AdminExamRecordQuestionVO();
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
        vo.setOptions(options.stream().map(this::toOptionVO).toList());
        return vo;
    }

    private AdminExamRecordOptionVO toOptionVO(ExamRecordQuestionOption option) {
        AdminExamRecordOptionVO vo = new AdminExamRecordOptionVO();
        vo.setOptionKey(option.getOptionKey());
        vo.setOptionContent(option.getOptionContent());
        vo.setSortNo(option.getSortNo());
        return vo;
    }

    private Map<Long, SysUser> listUserMap(List<Long> studentIds) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return new HashMap<>();
        }
        return sysUserMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user));
    }

    private Map<Long, List<ExamRecordQuestionOption>> listOptionMap(List<Long> recordQuestionIds) {
        if (CollectionUtils.isEmpty(recordQuestionIds)) {
            return new HashMap<>();
        }
        return examRecordQuestionOptionMapper.selectList(
                new LambdaQueryWrapper<ExamRecordQuestionOption>()
                        .in(ExamRecordQuestionOption::getRecordQuestionId, recordQuestionIds)
                        .orderByAsc(ExamRecordQuestionOption::getSortNo)
                        .orderByAsc(ExamRecordQuestionOption::getId)
        ).stream().collect(Collectors.groupingBy(ExamRecordQuestionOption::getRecordQuestionId));
    }

    private boolean matchStudentKeyword(AdminExamRecordPageVO vo, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        return containsIgnoreCase(vo.getStudentUsername(), normalized)
                || containsIgnoreCase(vo.getStudentRealName(), normalized);
    }

    private boolean containsIgnoreCase(String source, String keyword) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private boolean matchPassed(AdminExamRecordPageVO vo, Boolean passed) {
        return passed == null || passed.equals(vo.getPassed());
    }

    private boolean isPassed(BigDecimal totalScore, BigDecimal passScore) {
        return totalScore != null && passScore != null && totalScore.compareTo(passScore) >= 0;
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        try {
            ExamRecordStatusEnum.valueOf(normalized);
            return normalized;
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("考试记录状态不合法");
        }
    }

    private void normalizePage(AdminExamRecordQueryDTO queryDTO) {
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
