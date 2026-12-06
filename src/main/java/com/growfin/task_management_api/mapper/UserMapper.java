package com.growfin.task_management_api.mapper;

import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.dto.request.UserRequest;
import com.growfin.task_management_api.dto.response.UserResponse;

import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class UserMapper {

    public User toEntity(UserRequest request) {

        User user = new User();

        updateEntity(user, request);

        return user;
    }

    public UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }

    public void updateEntity(User user, UserRequest request) {

        user.setName(request.getName().trim());

        user.setEmail(
                request.getEmail()
                        .trim()
                        .toLowerCase(Locale.ROOT)
        );
    }
}