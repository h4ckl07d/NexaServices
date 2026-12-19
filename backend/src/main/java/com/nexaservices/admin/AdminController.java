package com.nexaservices.admin;

import com.nexaservices.admin.dto.AdminAuditLogResponse;
import com.nexaservices.admin.dto.AdminDashboardResponse;
import com.nexaservices.admin.dto.AdminUserResponse;
import com.nexaservices.admin.dto.UpdateAccountStatusRequest;
import com.nexaservices.admin.dto.UpdateUserRolesRequest;
import com.nexaservices.common.PageResponse;
import com.nexaservices.security.AppUserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Validated
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/v1/admin")
public class AdminController {
    private static final int MAX_PAGE_SIZE = 100;
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse dashboard() {
        return adminService.dashboard();
    }

    @GetMapping("/users")
    public PageResponse<AdminUserResponse> listUsers(
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return adminService.listUsers(PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "email")));
    }

    @GetMapping("/users/{id}")
    public AdminUserResponse getUser(@PathVariable UUID id) {
        return adminService.getUser(id);
    }

    @PutMapping("/users/{id}/status")
    public AdminUserResponse updateAccountStatus(@PathVariable UUID id,
            @Valid @RequestBody UpdateAccountStatusRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal, HttpServletRequest servletRequest) {
        return adminService.updateAccountStatus(id, principal.getId(), request.enabled(), servletRequest.getRemoteAddr());
    }

    @PutMapping("/users/{id}/roles")
    public AdminUserResponse updateRoles(@PathVariable UUID id, @Valid @RequestBody UpdateUserRolesRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal, HttpServletRequest servletRequest) {
        return adminService.updateRoles(id, principal.getId(), request.roles(), servletRequest.getRemoteAddr());
    }

    @GetMapping("/audit")
    public PageResponse<AdminAuditLogResponse> listAuditLogs(
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return adminService.listAuditLogs(PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))));
    }
}
