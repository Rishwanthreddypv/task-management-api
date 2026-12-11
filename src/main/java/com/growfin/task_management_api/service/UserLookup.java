package com.growfin.task_management_api.service;

import com.growfin.task_management_api.entity.User;

/** Read-only user lookup contract for consumers that do not need user CRUD. */
public interface UserLookup {

    User findUser(Long id);
}
