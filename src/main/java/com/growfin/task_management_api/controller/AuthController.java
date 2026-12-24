package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.request.LoginRequest;
import com.growfin.task_management_api.dto.response.LoginResponse;
import com.growfin.task_management_api.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return auth.login(request);
    }
}
