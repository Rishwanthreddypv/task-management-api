package com.growfin.task_management_api.security;

import com.growfin.task_management_api.repository.UserRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

public class JwtSubjectValidator implements OAuth2TokenValidator<Jwt> {

    private final UserRepository users;

    public JwtSubjectValidator(UserRepository users) {
        this.users = users;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        try {
            long id = Long.parseLong(jwt.getSubject());
            if (id > 0 && Long.toString(id).equals(jwt.getSubject()) && users.existsById(id)) {
                return OAuth2TokenValidatorResult.success();
            }
        } catch (NumberFormatException ignored) {
            // A missing or malformed subject cannot represent a database identity.
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid subject", null));
    }
}
