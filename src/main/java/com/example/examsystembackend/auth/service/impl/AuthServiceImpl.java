package com.example.examsystembackend.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.examsystembackend.auth.dto.LoginDTO;
import com.example.examsystembackend.auth.service.AuthService;
import com.example.examsystembackend.auth.vo.CurrentUserVO;
import com.example.examsystembackend.auth.vo.LoginVO;
import com.example.examsystembackend.common.context.LoginUser;
import com.example.examsystembackend.common.context.UserContext;
import com.example.examsystembackend.common.enums.ResultCodeEnum;
import com.example.examsystembackend.common.exception.BusinessException;
import com.example.examsystembackend.common.util.JwtUtil;
import com.example.examsystembackend.user.entity.SysUser;
import com.example.examsystembackend.user.mapper.SysUserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthServiceImpl(SysUserMapper sysUserMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.sysUserMapper = sysUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        // 登录只信任数据库中的用户状态和密码密文，校验通过后再签发 JWT。
        SysUser sysUser = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, loginDTO.getUsername())
                .last("LIMIT 1"));
        if (sysUser == null || !passwordEncoder.matches(loginDTO.getPassword(), sysUser.getPassword())) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }
        if (!Integer.valueOf(1).equals(sysUser.getStatus())) {
            throw new BusinessException(ResultCodeEnum.FORBIDDEN.getCode(), "用户已禁用");
        }
        if (Integer.valueOf(1).equals(sysUser.getDelFlag())) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }

        String token = jwtUtil.generateToken(sysUser.getId(), sysUser.getUsername(), sysUser.getRole());
        return new LoginVO(token, sysUser.getId(), sysUser.getUsername(), sysUser.getRealName(), sysUser.getRole());
    }

    @Override
    public CurrentUserVO currentUser() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED);
        }
        return new CurrentUserVO(
                loginUser.getUserId(),
                loginUser.getUsername(),
                loginUser.getRealName(),
                loginUser.getRole()
        );
    }
}
