package com.growfin.task_management_api.mapper;

import com.growfin.task_management_api.dto.request.UserRequest;
import com.growfin.task_management_api.dto.response.UserResponse;
import com.growfin.task_management_api.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserMapperTest {
    private final UserMapper mapper = new UserMapper();
    private UserRequest request;

    @BeforeEach
    void setUp() {
        request = new UserRequest();
        request.setName("Rahul");
        request.setEmail("rahul@gmail.com");
    }

    // Test 033: Create user entity with trimmed name and lowercase email; new ID is null.
    @Test
    void toEntity_ShouldNormalizeNameAndEmail() {
        request.setName("  Rahul  ");
        request.setEmail("  RAHUL@GMAIL.COM  ");
        User user = mapper.toEntity(request);
        assertNull(user.getId());
        assertEquals("Rahul", user.getName());
        assertEquals("rahul@gmail.com", user.getEmail());
    }

    // Test 034: To Response Should Map All Fields.
    @Test
    void toResponse_ShouldMapAllFields() {
        User user = new User("Rahul", "rahul@gmail.com");
        user.setId(1L);
        UserResponse result = mapper.toResponse(user);
        assertEquals(1L, result.getId());
        assertEquals("Rahul", result.getName());
        assertEquals("rahul@gmail.com", result.getEmail());
    }

    // Test 035: Normalize updated name and email while preserving user ID.
    @Test
    void updateEntity_ShouldNormalizeUpdatedValues() {
        User user = new User("Old", "old@gmail.com");
        user.setId(1L);
        request.setName("  Arun  ");
        request.setEmail("  ARUN@GMAIL.COM  ");
        mapper.updateEntity(user, request);
        assertEquals(1L, user.getId());
        assertEquals("Arun", user.getName());
        assertEquals("arun@gmail.com", user.getEmail());
    }
}
