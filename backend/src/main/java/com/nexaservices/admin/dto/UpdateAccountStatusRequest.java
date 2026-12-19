package com.nexaservices.admin.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateAccountStatusRequest(@NotNull Boolean enabled) {
}
