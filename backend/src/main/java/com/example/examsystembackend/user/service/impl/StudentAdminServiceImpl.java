package com.example.examsystembackend.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.examsystembackend.common.enums.UserRoleEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.common.result.PageResult;
import com.example.examsystembackend.user.dto.StudentCreateDTO;
import com.example.examsystembackend.user.dto.StudentQueryDTO;
import com.example.examsystembackend.user.dto.StudentStatusDTO;
import com.example.examsystembackend.user.dto.StudentUpdateDTO;
import com.example.examsystembackend.user.entity.SysUser;
import com.example.examsystembackend.user.mapper.SysUserMapper;
import com.example.examsystembackend.user.service.StudentAdminService;
import com.example.examsystembackend.user.vo.StudentVO;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class StudentAdminServiceImpl implements StudentAdminService {

    private static final String DEFAULT_PASSWORD = "123456";

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;

    public StudentAdminServiceImpl(SysUserMapper sysUserMapper, PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public PageResult<StudentVO> pageStudents(StudentQueryDTO queryDTO) {
        normalizePage(queryDTO);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, UserRoleEnum.STUDENT.name())
                .like(StringUtils.hasText(queryDTO.getUsername()), SysUser::getUsername, queryDTO.getUsername())
                .like(StringUtils.hasText(queryDTO.getRealName()), SysUser::getRealName, queryDTO.getRealName())
                .like(StringUtils.hasText(queryDTO.getStudentNo()), SysUser::getStudentNo, queryDTO.getStudentNo())
                .eq(queryDTO.getStatus() != null, SysUser::getStatus, queryDTO.getStatus())
                .orderByDesc(SysUser::getCreateTime);

        IPage<SysUser> page = sysUserMapper.selectPage(new Page<>(queryDTO.getCurrent(), queryDTO.getSize()), wrapper);
        List<StudentVO> records = page.getRecords().stream().map(this::toStudentVO).toList();
        return PageResult.of(records, page.getTotal(), queryDTO.getCurrent(), queryDTO.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createStudent(StudentCreateDTO createDTO) {
        // 学生管理接口只能创建 STUDENT 账号，密码沿用登录模块的 BCrypt 存储方式。
        String username = createDTO.getUsername().trim();
        validateUsernameUnique(username);
        validateStudentNoUnique(createDTO.getStudentNo(), null);
        validateStatus(createDTO.getStatus());

        SysUser student = new SysUser();
        student.setUsername(username);
        student.setPassword(passwordEncoder.encode(resolvePassword(createDTO.getPassword())));
        student.setRealName(createDTO.getRealName().trim());
        student.setStudentNo(trimToNull(createDTO.getStudentNo()));
        student.setPhone(trimToNull(createDTO.getPhone()));
        student.setEmail(trimToNull(createDTO.getEmail()));
        student.setRole(UserRoleEnum.STUDENT.name());
        student.setStatus(createDTO.getStatus() == null ? 1 : createDTO.getStatus());
        student.setDelFlag(0);
        sysUserMapper.insert(student);
        return student.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStudent(Long studentId, StudentUpdateDTO updateDTO) {
        SysUser student = requireStudent(studentId);
        validateStudentNoUnique(updateDTO.getStudentNo(), student.getId());
        validateStatus(updateDTO.getStatus());

        SysUser update = new SysUser();
        update.setId(student.getId());
        update.setRealName(updateDTO.getRealName().trim());
        update.setStudentNo(trimToNull(updateDTO.getStudentNo()));
        update.setPhone(trimToNull(updateDTO.getPhone()));
        update.setEmail(trimToNull(updateDTO.getEmail()));
        update.setStatus(updateDTO.getStatus() == null ? student.getStatus() : updateDTO.getStatus());
        sysUserMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStudentStatus(Long studentId, StudentStatusDTO statusDTO) {
        SysUser student = requireStudent(studentId);
        validateStatus(statusDTO.getStatus());

        SysUser update = new SysUser();
        update.setId(student.getId());
        update.setStatus(statusDTO.getStatus());
        sysUserMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long studentId) {
        SysUser student = requireStudent(studentId);

        SysUser update = new SysUser();
        update.setId(student.getId());
        update.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        sysUserMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteStudent(Long studentId) {
        SysUser student = requireStudent(studentId);
        sysUserMapper.deleteById(student.getId());
    }

    private SysUser requireStudent(Long studentId) {
        if (studentId == null) {
            throw new BusinessException("学生不存在");
        }
        SysUser user = sysUserMapper.selectById(studentId);
        if (user == null) {
            throw new BusinessException("学生不存在");
        }
        if (UserRoleEnum.ADMIN.name().equals(user.getRole())) {
            throw new BusinessException("不能操作管理员账号");
        }
        if (!UserRoleEnum.STUDENT.name().equals(user.getRole())) {
            throw new BusinessException("学生不存在");
        }
        return user;
    }

    private void validateUsernameUnique(String username) {
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (count != null && count > 0) {
            throw new BusinessException("用户名已存在");
        }
    }

    private void validateStudentNoUnique(String studentNo, Long excludeId) {
        if (!StringUtils.hasText(studentNo)) {
            return;
        }
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStudentNo, studentNo.trim())
                .ne(excludeId != null, SysUser::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException("学号已存在");
        }
    }

    private void validateStatus(Integer status) {
        if (status == null) {
            return;
        }
        if (!Integer.valueOf(0).equals(status) && !Integer.valueOf(1).equals(status)) {
            throw new BusinessException("状态值不合法");
        }
    }

    private String resolvePassword(String password) {
        if (!StringUtils.hasText(password)) {
            return DEFAULT_PASSWORD;
        }
        return password;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private StudentVO toStudentVO(SysUser student) {
        StudentVO vo = new StudentVO();
        BeanUtils.copyProperties(student, vo);
        return vo;
    }

    private void normalizePage(StudentQueryDTO queryDTO) {
        if (queryDTO.getCurrent() == null || queryDTO.getCurrent() < 1) {
            queryDTO.setCurrent(1L);
        }
        if (queryDTO.getSize() == null || queryDTO.getSize() < 1) {
            queryDTO.setSize(10L);
        }
        if (queryDTO.getSize() > 100) {
            queryDTO.setSize(100L);
        }
    }
}
