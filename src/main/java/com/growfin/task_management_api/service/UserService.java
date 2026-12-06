package com.growfin.task_management_api.service;

import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.dto.request.UserRequest;
import com.growfin.task_management_api.dto.response.UserResponse;
import com.growfin.task_management_api.repository.UserRepository;
import com.growfin.task_management_api.repository.TaskRepository;
import com.growfin.task_management_api.mapper.UserMapper;
import com.growfin.task_management_api.exception.ResourceNotFoundException;
import com.growfin.task_management_api.exception.DuplicateEmailException;
import com.growfin.task_management_api.exception.ConflictException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final UserMapper userMapper;

    private static final Logger log =
            LoggerFactory.getLogger(UserService.class);

    public UserService(UserRepository userRepository,
                       TaskRepository taskRepository,
                       UserMapper userMapper) {

        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createUser(UserRequest request) {

        if (userRepository.existsByEmailIgnoreCase(
        request.getEmail().trim())) { 

            throw new DuplicateEmailException(
                    "Email already exists"
            );
        }

        User user = userMapper.toEntity(request);

        User savedUser = userRepository.save(user);

        log.info("User created with id={}", savedUser.getId());

        return userMapper.toResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {

        User user = findUser(id);

        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateUser(Long id, UserRequest request) {

        User user = findUser(id);

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(
        request.getEmail().trim(), id)) { 

            throw new DuplicateEmailException(
                    "Email already belongs to another user"
            );
        }

        userMapper.updateEntity(user, request);

        User updatedUser = userRepository.save(user);

        log.info("User updated with id={}", id);

        return userMapper.toResponse(updatedUser);
    }

    @Transactional
    public void deleteUser(Long id) {

        User user = findUser(id);

        if (taskRepository.existsByUser_Id(id)) {

            throw new ConflictException(
                    "Cannot delete user with assigned tasks"
            );
        }

        userRepository.delete(user);

        log.info("User deleted with id={}", id);
    }

    private User findUser(Long id) {

        return userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with id: " + id
                        )
                );
    }
}