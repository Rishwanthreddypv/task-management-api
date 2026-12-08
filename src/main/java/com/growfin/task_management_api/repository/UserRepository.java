package com.growfin.task_management_api.repository;

import com.growfin.task_management_api.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository
        extends JpaRepository<User, Long> {
                                //< Entity, type of the Pk>
   
    boolean existsByEmailIgnoreCase(String email); // While creating a user

        // While Updating a user
    boolean existsByEmailIgnoreCaseAndIdNot(
            String email, Long id);
}