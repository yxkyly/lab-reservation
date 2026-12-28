package com.wzu.labreserve.service;

import com.wzu.labreserve.dto.AuthDtos;
import com.wzu.labreserve.vo.AuthVos;

public interface AuthService {

    AuthVos.RegisterVO register(AuthDtos.RegisterRequest request);

    AuthVos.LoginVO login(AuthDtos.LoginRequest request);

    void logout();

    AuthVos.CurrentUserVO currentUser();
}
