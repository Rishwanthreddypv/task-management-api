package com.growfin.task_management_api.dto.response;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}
