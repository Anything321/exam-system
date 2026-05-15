package com.example.examsystembackend.auth.service;

import com.example.examsystembackend.auth.dto.LoginDTO;
import com.example.examsystembackend.auth.vo.CurrentUserVO;
import com.example.examsystembackend.auth.vo.LoginVO;

public interface AuthService {

    LoginVO login(LoginDTO loginDTO);

    CurrentUserVO currentUser();
}
