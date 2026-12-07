package com.tenantflow.dto;

import com.tenantflow.entity.Role;

public record AuthResponse(String token, Long userId, Long tenantId, String email, String userName, String companyName, Role role) {}
