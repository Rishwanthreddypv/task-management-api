// DAY 2 - Mini Project 3 - System Design
// Purpose: Request body shared by the fake email provider and background worker.
package com.growfin.task_management_api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailMessage(
        @NotBlank @Email @Size(max = 255) String to,
        @NotBlank @Size(max = 255) String subject,
        @NotBlank @Size(max = 2000) String body) {
}
