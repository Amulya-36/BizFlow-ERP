package com.tenantflow.dto;

import com.tenantflow.entity.Role;
import com.tenantflow.entity.User;

public record StaffResponse(Long id, String name, String email, Role role, boolean active) {
    public static StaffResponse from(User user) { return new StaffResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.isActive()); }
}
