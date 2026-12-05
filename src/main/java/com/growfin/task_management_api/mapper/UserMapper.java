package com.growfin.task_management_api.mapper;

import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.dto.request.UserRequest;
import com.growfin.task_management_api.dto.response.UserResponse;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    //User requestdto to entity
    public User toEntity(UserRequest request) {

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());

        return user;
    }

        //Converts to user responsedto
    public UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }

    
    public void updateEntity(User user, UserRequest request) {

        user.setName(request.getName());
        user.setEmail(request.getEmail());
    }
}