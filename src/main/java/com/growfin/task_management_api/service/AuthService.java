package com.growfin.task_management_api.service;

import com.growfin.task_management_api.dto.request.LoginRequest;
import com.growfin.task_management_api.dto.response.LoginResponse;
import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtService tokens;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtService tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.dummyHash = passwords.encode("dummy-verification-value");
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();
        if (username == null || password == null || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Invalid credentials");
        }
        User user = users.findByEmailIgnoreCase(username.trim()).orElse(null);
        // Perform BCrypt verification even if no account or credential exists.
        String hash = user == null ? null : user.getPasswordHash();
        boolean matches = passwords.matches(password, hash == null ? dummyHash : hash);
        if (!matches || hash == null) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return tokens.issue(user.getId());
    }
}
