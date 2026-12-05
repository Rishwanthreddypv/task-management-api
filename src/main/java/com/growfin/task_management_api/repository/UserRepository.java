package com.growfin.task_management_api.repository;

import com.growfin.task_management_api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository
        extends JpaRepository<User, Long> {

    // While creating a new user            
    boolean existsByEmail(String email);

    //While updating an existing User
    boolean existsByEmailAndIdNot(String email, Long id);
}