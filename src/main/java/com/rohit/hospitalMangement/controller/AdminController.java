package com.rohit.hospitalMangement.controller;

import com.rohit.hospitalMangement.DTO.AdminDashboardReport;
import com.rohit.hospitalMangement.DTO.AdminUserResponse;
import com.rohit.hospitalMangement.DTO.AuditLogResponse;
import com.rohit.hospitalMangement.DTO.UpdateUserRoleRequest;
import com.rohit.hospitalMangement.DTO.UpdateUserStatusRequest;
import com.rohit.hospitalMangement.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/status")
    public ResponseEntity<String> getAdminStatus() {
        return ResponseEntity.ok("Admin controller is operational");
    }

    // 1. List all users with optional filters by role and enabled status
    @GetMapping("/users")
    public ResponseEntity<List<AdminUserResponse>> getAllUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean enabled) {
        return ResponseEntity.ok(adminService.getAllUsers(role, enabled));
    }

    // 2. Get user details by ID
    @GetMapping("/users/{id}")
    public ResponseEntity<AdminUserResponse> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getUserById(id));
    }

    // 3. Update a user's role (ADMIN, DOCTOR, PATIENT)
    @PutMapping("/users/{id}/role")
    public ResponseEntity<AdminUserResponse> updateUserRole(
            @PathVariable Long id,
            @RequestBody UpdateUserRoleRequest request,
            Authentication authentication) {
        String actor = extractActor(authentication);
        String role = request != null ? request.getRole() : null;
        return ResponseEntity.ok(adminService.updateUserRole(id, role, actor));
    }

    // 4. Enable or disable a user account
    @PutMapping("/users/{id}/status")
    public ResponseEntity<AdminUserResponse> updateUserStatus(
            @PathVariable Long id,
            @RequestBody UpdateUserStatusRequest request,
            Authentication authentication) {
        String actor = extractActor(authentication);
        Boolean enabled = request != null ? request.getEnabled() : null;
        return ResponseEntity.ok(adminService.updateUserStatus(id, enabled, actor));
    }

    // 5. Delete a user account
    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            Authentication authentication) {
        String actor = extractActor(authentication);
        adminService.deleteUser(id, actor);
        return ResponseEntity.noContent().build();
    }

    // 6. Get paginated audit logs with optional actor and action filters
    @GetMapping("/audit-logs")
    public ResponseEntity<Page<AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getAuditLogs(actor, action, page, size));
    }

    // 7. Get admin dashboard report (totals, role & blood group breakdowns, department & doctor analytics)
    @GetMapping("/reports/dashboard")
    public ResponseEntity<AdminDashboardReport> getDashboardReport() {
        return ResponseEntity.ok(adminService.getDashboardReport());
    }

    private String extractActor(Authentication authentication) {
        return (authentication != null && authentication.getName() != null)
                ? authentication.getName()
                : "system";
    }
}
