package com.rohit.hospitalMangement.service;

import com.rohit.hospitalMangement.DTO.AdminDashboardReport;
import com.rohit.hospitalMangement.DTO.AdminUserResponse;
import com.rohit.hospitalMangement.DTO.AuditLogResponse;
import com.rohit.hospitalMangement.Entity.AuditLog;
import com.rohit.hospitalMangement.Entity.Users;
import com.rohit.hospitalMangement.repository.AppointmentRepository;
import com.rohit.hospitalMangement.repository.AuditLogRepository;
import com.rohit.hospitalMangement.repository.DepartmentRepository;
import com.rohit.hospitalMangement.repository.DoctorRepository;
import com.rohit.hospitalMangement.repository.InsuranceRepository;
import com.rohit.hospitalMangement.repository.PatientRepository;
import com.rohit.hospitalMangement.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "DOCTOR", "PATIENT");
    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final AppointmentRepository appointmentRepository;
    private final InsuranceRepository insuranceRepository;

    public List<AdminUserResponse> getAllUsers(String role, Boolean enabled) {
        String normalizedRole = (role != null && !role.isBlank()) ? normalizeRole(role) : null;
        if (normalizedRole != null && !ALLOWED_ROLES.contains(normalizedRole)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid role filter '" + role + "'. Allowed roles: " + ALLOWED_ROLES
            );
        }

        List<Users> users;
        if (normalizedRole != null && enabled != null) {
            users = userRepository.findByRoleIgnoreCaseAndEnabled(normalizedRole, enabled);
        } else if (normalizedRole != null) {
            users = userRepository.findByRoleIgnoreCase(normalizedRole);
        } else if (enabled != null) {
            users = userRepository.findByEnabled(enabled);
        } else {
            users = userRepository.findAll();
        }

        return users.stream().map(this::toUserResponse).toList();
    }

    public AdminUserResponse getUserById(Long id) {
        Users user = findUserOrThrow(id);
        return toUserResponse(user);
    }

    @Transactional
    public AdminUserResponse updateUserRole(Long id, String rawRole, String actorUsername) {
        if (rawRole == null || rawRole.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role is required");
        }

        String newRole = normalizeRole(rawRole);
        if (!ALLOWED_ROLES.contains(newRole)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid role '" + rawRole + "'. Allowed roles: " + ALLOWED_ROLES
            );
        }

        Users user = findUserOrThrow(id);
        if (user.getUsername().equals(actorUsername) && !"ADMIN".equals(newRole)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admins cannot remove their own ADMIN role"
            );
        }

        String previousRole = user.getRole();
        user.setRole(newRole);
        Users savedUser = userRepository.save(user);

        recordAuditLog(
                actorUsername,
                "USER_ROLE_UPDATED",
                "USER",
                String.valueOf(savedUser.getId()),
                "Changed role of '" + savedUser.getUsername() + "' from " + previousRole + " to " + newRole
        );

        return toUserResponse(savedUser);
    }

    @Transactional
    public AdminUserResponse updateUserStatus(Long id, Boolean enabled, String actorUsername) {
        if (enabled == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'enabled' is required");
        }

        Users user = findUserOrThrow(id);
        if (user.getUsername().equals(actorUsername) && !enabled) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admins cannot disable their own account"
            );
        }

        boolean previousStatus = user.isEnabled();
        user.setEnabled(enabled);
        Users savedUser = userRepository.save(user);

        recordAuditLog(
                actorUsername,
                "USER_STATUS_UPDATED",
                "USER",
                String.valueOf(savedUser.getId()),
                "Changed account status of '" + savedUser.getUsername()
                        + "' from " + (previousStatus ? "ENABLED" : "DISABLED")
                        + " to " + (enabled ? "ENABLED" : "DISABLED")
        );

        return toUserResponse(savedUser);
    }

    @Transactional
    public void deleteUser(Long id, String actorUsername) {
        Users user = findUserOrThrow(id);
        if (user.getUsername().equals(actorUsername)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admins cannot delete their own account"
            );
        }

        String deletedUsername = user.getUsername();
        String deletedRole = user.getRole();
        userRepository.delete(user);

        recordAuditLog(
                actorUsername,
                "USER_DELETED",
                "USER",
                String.valueOf(id),
                "Deleted user '" + deletedUsername + "' with role " + deletedRole
        );
    }

    public Page<AuditLogResponse> getAuditLogs(String actorUsername, String action, int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page index must be >= 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and " + MAX_PAGE_SIZE
            );
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        boolean hasActor = actorUsername != null && !actorUsername.isBlank();
        boolean hasAction = action != null && !action.isBlank();

        Page<AuditLog> logs;
        if (hasActor && hasAction) {
            logs = auditLogRepository.findByActorUsernameIgnoreCaseAndActionIgnoreCase(
                    actorUsername.trim(), action.trim(), pageable
            );
        } else if (hasActor) {
            logs = auditLogRepository.findByActorUsernameIgnoreCase(actorUsername.trim(), pageable);
        } else if (hasAction) {
            logs = auditLogRepository.findByActionIgnoreCase(action.trim(), pageable);
        } else {
            logs = auditLogRepository.findAll(pageable);
        }

        return logs.map(this::toAuditLogResponse);
    }

    public AdminDashboardReport getDashboardReport() {
        Map<String, Long> usersByRole = new LinkedHashMap<>();
        for (Object[] row : userRepository.countUsersByRole()) {
            usersByRole.put(String.valueOf(row[0]), toLong(row[1]));
        }

        Map<String, Long> patientsByBloodGroup = new LinkedHashMap<>();
        for (Object[] row : patientRepository.countPatientsByBloodGroup()) {
            patientsByBloodGroup.put(String.valueOf(row[0]), toLong(row[1]));
        }

        List<AdminDashboardReport.DepartmentAppointmentSummary> appointmentsByDepartment =
                departmentRepository.findDepartmentAppointmentCounts().stream()
                        .map(row -> AdminDashboardReport.DepartmentAppointmentSummary.builder()
                                .departmentId(toLong(row[0]))
                                .departmentName(String.valueOf(row[1]))
                                .doctorCount(toLong(row[2]))
                                .appointmentCount(toLong(row[3]))
                                .build())
                        .toList();

        List<AdminDashboardReport.DoctorWorkloadSummary> doctorWorkload =
                doctorRepository.findDoctorWorkload().stream()
                        .map(row -> AdminDashboardReport.DoctorWorkloadSummary.builder()
                                .doctorId(toLong(row[0]))
                                .doctorName(String.valueOf(row[1]))
                                .specialization(row[2] != null ? String.valueOf(row[2]) : null)
                                .appointmentCount(toLong(row[3]))
                                .build())
                        .toList();

        return AdminDashboardReport.builder()
                .totalUsers(userRepository.count())
                .activeUsers(userRepository.countByEnabled(true))
                .disabledUsers(userRepository.countByEnabled(false))
                .totalPatients(patientRepository.count())
                .totalDoctors(doctorRepository.count())
                .totalDepartments(departmentRepository.count())
                .totalAppointments(appointmentRepository.count())
                .totalInsurancePolicies(insuranceRepository.count())
                .usersByRole(usersByRole)
                .patientsByBloodGroup(patientsByBloodGroup)
                .appointmentsByDepartment(appointmentsByDepartment)
                .doctorWorkload(doctorWorkload)
                .build();
    }

    private Users findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found with ID: " + id
                ));
    }

    private void recordAuditLog(String actorUsername, String action, String targetType, String targetId, String details) {
        AuditLog entry = AuditLog.builder()
                .actorUsername(actorUsername != null && !actorUsername.isBlank() ? actorUsername : "system")
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .details(details)
                .build();
        auditLogRepository.save(entry);
    }

    private String normalizeRole(String rawRole) {
        String cleaned = rawRole.trim().toUpperCase();
        return cleaned.startsWith("ROLE_") ? cleaned.substring(5) : cleaned;
    }

    private AdminUserResponse toUserResponse(Users user) {
        return AdminUserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .providerType(user.getProviderType())
                .enabled(user.isEnabled())
                .build();
    }

    private AuditLogResponse toAuditLogResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .actorUsername(log.getActorUsername())
                .action(log.getAction())
                .targetType(log.getTargetType())
                .targetId(log.getTargetId())
                .details(log.getDetails())
                .timestamp(log.getTimestamp())
                .build();
    }

    private long toLong(Object value) {
        return ((Number) value).longValue();
    }
}
