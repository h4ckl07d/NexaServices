package com.nexaservices.admin;

import com.nexaservices.admin.dto.AdminAuditLogResponse;
import com.nexaservices.admin.dto.AdminDashboardResponse;
import com.nexaservices.admin.dto.AdminUserResponse;
import com.nexaservices.audit.AuditLogRepository;
import com.nexaservices.audit.AuditService;
import com.nexaservices.common.PageResponse;
import com.nexaservices.document.DocumentRepository;
import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.invoice.InvoiceRepository;
import com.nexaservices.invoice.InvoiceStatus;
import com.nexaservices.ticket.TicketRepository;
import com.nexaservices.ticket.TicketStatus;
import com.nexaservices.user.Role;
import com.nexaservices.user.RoleRepository;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final InvoiceRepository invoiceRepository;
    private final DocumentRepository documentRepository;
    private final TicketRepository ticketRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;

    public AdminService(UserRepository userRepository, RoleRepository roleRepository,
                        InvoiceRepository invoiceRepository, DocumentRepository documentRepository,
                        TicketRepository ticketRepository, AuditLogRepository auditLogRepository,
                        AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.invoiceRepository = invoiceRepository;
        this.documentRepository = documentRepository;
        this.ticketRepository = ticketRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse dashboard() {
        long totalUsers = userRepository.count();
        return new AdminDashboardResponse(totalUsers, userRepository.countByEnabledTrue(),
                totalUsers - userRepository.countByEnabledTrue(), userRepository.countByRoles_Name("CUSTOMER"),
                userRepository.countByRoles_Name("SUPPORT_AGENT"), userRepository.countByRoles_Name("ADMIN"),
                invoiceRepository.count(), invoiceRepository.countByStatus(InvoiceStatus.DRAFT),
                invoiceRepository.countByStatus(InvoiceStatus.ISSUED),
                invoiceRepository.countByStatus(InvoiceStatus.PAID), invoiceRepository.countByStatus(InvoiceStatus.OVERDUE),
                documentRepository.count(), ticketRepository.count(), ticketRepository.countByStatus(TicketStatus.OPEN),
                ticketRepository.countByStatus(TicketStatus.IN_PROGRESS), ticketRepository.countByStatus(TicketStatus.RESOLVED),
                ticketRepository.countByStatus(TicketStatus.CLOSED));
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> listUsers(Pageable pageable) {
        Page<User> users = userRepository.findAll(pageable);
        return PageResponse.of(users.getContent().stream().map(AdminUserResponse::from).toList(),
                users.getNumber(), users.getSize(), users.getTotalElements());
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUser(UUID userId) {
        return AdminUserResponse.from(findUser(userId));
    }

    @Transactional
    public AdminUserResponse updateAccountStatus(UUID targetId, UUID actorId, boolean enabled, String ipAddress) {
        User target = findUser(targetId);
        if (targetId.equals(actorId) && !enabled) {
            throw new InvalidAdministrativeRequestException("An administrator cannot deactivate their own account");
        }
        if (target.isEnabled() == enabled) return AdminUserResponse.from(target);
        if (!enabled && isAdmin(target) && target.isEnabled() && userRepository.countByEnabledTrueAndRoles_Name("ADMIN") <= 1) {
            throw new InvalidAdministrativeRequestException("At least one active administrator must remain");
        }
        target.setEnabled(enabled);
        auditService.record(actorId, "ADMIN_ACCOUNT_STATUS_CHANGED",
                "Changed account status for user " + targetId + " to " + (enabled ? "ACTIVE" : "INACTIVE"), ipAddress);
        return AdminUserResponse.from(target);
    }

    @Transactional
    public AdminUserResponse updateRoles(UUID targetId, UUID actorId, Set<AdminRole> requestedRoles, String ipAddress) {
        User target = findUser(targetId);
        Set<String> currentNames = target.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        Set<String> requestedNames = requestedRoles.stream().map(Enum::name).collect(Collectors.toSet());
        if (targetId.equals(actorId) && !requestedNames.contains("ADMIN")) {
            throw new InvalidAdministrativeRequestException("An administrator cannot remove their own ADMIN role");
        }
        if (target.isEnabled() && currentNames.contains("ADMIN") && !requestedNames.contains("ADMIN")
                && userRepository.countByEnabledTrueAndRoles_Name("ADMIN") <= 1) {
            throw new InvalidAdministrativeRequestException("At least one active administrator must remain");
        }
        if (currentNames.equals(requestedNames)) return AdminUserResponse.from(target);

        Set<Role> roles = requestedNames.stream().map(name -> roleRepository.findByName(name)
                .orElseThrow(() -> new InvalidAdministrativeRequestException("Role is not available: " + name)))
                .collect(Collectors.toSet());
        target.replaceRoles(roles);
        auditService.record(actorId, "ADMIN_USER_ROLES_CHANGED",
                "Changed roles for user " + targetId + " to " + requestedNames.stream().sorted().toList(), ipAddress);
        return AdminUserResponse.from(target);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminAuditLogResponse> listAuditLogs(Pageable pageable) {
        Page<AdminAuditLogResponse> logs = auditLogRepository.findAllByOrderByCreatedAtDescIdDesc(pageable)
                .map(AdminAuditLogResponse::from);
        return PageResponse.of(logs.getContent(), logs.getNumber(), logs.getSize(), logs.getTotalElements());
    }

    private User findUser(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    private boolean isAdmin(User user) {
        return user.getRoles().stream().anyMatch(role -> role.getName().equals("ADMIN"));
    }
}
