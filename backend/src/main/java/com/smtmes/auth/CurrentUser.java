package com.smtmes.auth;

public record CurrentUser(Long id, String username, String displayName, String role, String workerNo) {
}
