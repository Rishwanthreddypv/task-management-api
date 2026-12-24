// DAY 2 - Mini Project 3 - System Design
// Purpose: Represent the email queue lifecycle, including temporary worker claims.
package com.growfin.task_management_api.enums;

public enum EmailJobStatus {
    PENDING,
    PROCESSING,
    DONE,
    DEAD
}
