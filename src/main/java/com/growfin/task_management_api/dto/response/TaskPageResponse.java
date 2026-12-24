// DAY 2 - Mini Project 3 - System Design
// Purpose: Return one cursor-based page of tasks and the next cursor.
package com.growfin.task_management_api.dto.response;

import java.util.List;

public record TaskPageResponse(List<TaskResponse> items, String nextCursor) {
}
