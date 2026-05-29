package com.example.examsystembackend.auth.controller;

import com.example.examsystembackend.auth.dto.LoginDTO;
import com.example.examsystembackend.auth.service.AuthService;
import com.example.examsystembackend.auth.vo.CurrentUserVO;
import com.example.examsystembackend.auth.vo.LoginVO;
import com.example.examsystembackend.common.result.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    // 认证入口：登录签发 token，current-user 用于前端刷新后恢复登录用户信息。
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        return Result.success(authService.login(loginDTO));
    }

    @GetMapping("/current-user")
    public Result<CurrentUserVO> currentUser() {
        return Result.success(authService.currentUser());
    }
}
