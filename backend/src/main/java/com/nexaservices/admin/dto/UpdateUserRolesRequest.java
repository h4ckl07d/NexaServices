package com.nexaservices.admin.dto;

import com.nexaservices.admin.AdminRole;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateUserRolesRequest(@NotEmpty @Size(max = 3) Set<AdminRole> roles) {
}
