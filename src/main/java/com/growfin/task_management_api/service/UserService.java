package com.growfin.task_management_api.service;

import com.growfin.task_management_api.entity.User;

import com.growfin.task_management_api.dto.request.UserRequest;
import com.growfin.task_management_api.dto.request.UserCreateRequest;
import com.growfin.task_management_api.dto.response.UserResponse;

import com.growfin.task_management_api.repository.UserRepository;
import com.growfin.task_management_api.repository.TaskRepository;

import com.growfin.task_management_api.mapper.UserMapper;

import com.growfin.task_management_api.exception.ResourceNotFoundException;
import com.growfin.task_management_api.exception.DuplicateEmailException;
import com.growfin.task_management_api.exception.ConflictException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService implements UserLookup {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       TaskRepository taskRepository,
                       UserMapper userMapper, PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {

        if (userRepository.existsByEmailIgnoreCase(
                request.getEmail().trim())) {

            throw new DuplicateEmailException(
                    "Email already exists"
            );
        }

        User user = userMapper.toEntity(request);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        User savedUser = userRepository.save(user);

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
    public UserResponse updateUser(
            Long id, UserRequest request, Long authenticatedUserId) {

        User user = findUser(id);
        verifyOwner(user, authenticatedUserId);

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(
                request.getEmail().trim(), id)) {

            throw new DuplicateEmailException(
                    "Email already exists"
            );
        }

        userMapper.updateEntity(user, request);

        User updatedUser = userRepository.save(user);

        return userMapper.toResponse(updatedUser);
    }

    @Transactional
    public void deleteUser(Long id, Long authenticatedUserId) {

        User user = findUser(id);
        verifyOwner(user, authenticatedUserId);

        if (taskRepository.existsByUser_Id(id)) {

            throw new ConflictException(
                    "Cannot delete user with assigned tasks"
            );
        }

        userRepository.delete(user);
    }

    private void verifyOwner(User user, Long authenticatedUserId) {
        if (!user.getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("You can only modify your own account");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public User findUser(Long id) {

        return userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with id: " + id
                        )
                );
    }
}
