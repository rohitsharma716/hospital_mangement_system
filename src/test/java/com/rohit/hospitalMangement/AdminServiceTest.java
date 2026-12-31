package com.rohit.hospitalMangement;

import com.rohit.hospitalMangement.DTO.AdminDashboardReport;
import com.rohit.hospitalMangement.DTO.AdminUserResponse;
import com.rohit.hospitalMangement.DTO.AuditLogResponse;
import com.rohit.hospitalMangement.Entity.AuditLog;
import com.rohit.hospitalMangement.Entity.Users;
import com.rohit.hospitalMangement.Entity.type.BloodGroup;
import com.rohit.hospitalMangement.repository.AppointmentRepository;
import com.rohit.hospitalMangement.repository.AuditLogRepository;
import com.rohit.hospitalMangement.repository.DepartmentRepository;
import com.rohit.hospitalMangement.repository.DoctorRepository;
import com.rohit.hospitalMangement.repository.InsuranceRepository;
import com.rohit.hospitalMangement.repository.PatientRepository;
import com.rohit.hospitalMangement.repository.UserRepository;
import com.rohit.hospitalMangement.service.AdminService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private InsuranceRepository insuranceRepository;

    @InjectMocks
    private AdminService adminService;

    @Test
    void getAllUsers_withRoleAndStatusFilter() {
        Users user = Users.builder()
                .id(2L)
                .username("dr_jane")
                .password("secret-hash")
                .role("DOCTOR")
                .enabled(true)
                .build();

        when(userRepository.findByRoleIgnoreCaseAndEnabled("DOCTOR", true)).thenReturn(List.of(user));

        List<AdminUserResponse> result = adminService.getAllUsers("ROLE_DOCTOR", true);

        assertEquals(1, result.size());
        assertEquals("dr_jane", result.get(0).getUsername());
        assertEquals("DOCTOR", result.get(0).getRole());
        assertTrue(result.get(0).isEnabled());
    }

    @Test
    void getAllUsers_withInvalidRole_throwsBadRequest() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminService.getAllUsers("SUPERUSER", null)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateUserRole_updatesRoleAndRecordsAuditLog() {
        Users user = Users.builder()
                .id(3L)
                .username("john")
                .role("PATIENT")
                .enabled(true)
                .build();

        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(Users.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminUserResponse response = adminService.updateUserRole(3L, "role_doctor", "admin");

        assertEquals("DOCTOR", response.getRole());

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertEquals("admin", captor.getValue().getActorUsername());
        assertEquals("USER_ROLE_UPDATED", captor.getValue().getAction());
        assertEquals("3", captor.getValue().getTargetId());
        assertTrue(captor.getValue().getDetails().contains("PATIENT"));
        assertTrue(captor.getValue().getDetails().contains("DOCTOR"));
    }

    @Test
    void updateUserRole_preventsAdminSelfDemotion() {
        Users admin = Users.builder()
                .id(1L)
                .username("admin")
                .role("ADMIN")
                .enabled(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminService.updateUserRole(1L, "PATIENT", "admin")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(userRepository, never()).save(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void updateUserStatus_disablesUserAndRecordsAuditLog() {
        Users user = Users.builder()
                .id(4L)
                .username("alice")
                .role("PATIENT")
                .enabled(true)
                .build();

        when(userRepository.findById(4L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(Users.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminUserResponse response = adminService.updateUserStatus(4L, false, "admin");

        assertFalse(response.isEnabled());
        assertFalse(user.isEnabled());
        verify(auditLogRepository).save(argThat(log ->
                "USER_STATUS_UPDATED".equals(log.getAction()) && "4".equals(log.getTargetId())
        ));
    }

    @Test
    void updateUserStatus_preventsAdminSelfDisable() {
        Users admin = Users.builder()
                .id(1L)
                .username("admin")
                .role("ADMIN")
                .enabled(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminService.updateUserStatus(1L, false, "admin")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteUser_deletesUserAndRecordsAuditLog() {
        Users user = Users.builder()
                .id(5L)
                .username("bob")
                .role("PATIENT")
                .enabled(true)
                .build();

        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        adminService.deleteUser(5L, "admin");

        verify(userRepository).delete(user);
        verify(auditLogRepository).save(argThat(log ->
                "USER_DELETED".equals(log.getAction()) && log.getDetails().contains("bob")
        ));
    }

    @Test
    void deleteUser_preventsAdminSelfDelete() {
        Users admin = Users.builder()
                .id(1L)
                .username("admin")
                .role("ADMIN")
                .enabled(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminService.deleteUser(1L, "admin")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(userRepository, never()).delete(any());
    }

    @Test
    void getUserById_missingUser_throwsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminService.getUserById(99L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getAuditLogs_filtersByActorAndAction() {
        AuditLog log = AuditLog.builder()
                .id(10L)
                .actorUsername("admin")
                .action("USER_ROLE_UPDATED")
                .targetType("USER")
                .targetId("3")
                .details("Changed role")
                .timestamp(LocalDateTime.now())
                .build();

        when(auditLogRepository.findByActorUsernameIgnoreCaseAndActionIgnoreCase(
                eq("admin"), eq("USER_ROLE_UPDATED"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(log)));

        Page<AuditLogResponse> result = adminService.getAuditLogs("admin", "USER_ROLE_UPDATED", 0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals("USER_ROLE_UPDATED", result.getContent().get(0).getAction());
    }

    @Test
    void getAuditLogs_invalidPagination_throwsBadRequest() {
        assertThrows(ResponseStatusException.class, () -> adminService.getAuditLogs(null, null, -1, 10));
        assertThrows(ResponseStatusException.class, () -> adminService.getAuditLogs(null, null, 0, 0));
        assertThrows(ResponseStatusException.class, () -> adminService.getAuditLogs(null, null, 0, 101));
    }

    @Test
    void getDashboardReport_aggregatesAllMetrics() {
        when(userRepository.count()).thenReturn(6L);
        when(userRepository.countByEnabled(true)).thenReturn(5L);
        when(userRepository.countByEnabled(false)).thenReturn(1L);
        when(patientRepository.count()).thenReturn(5L);
        when(doctorRepository.count()).thenReturn(5L);
        when(departmentRepository.count()).thenReturn(5L);
        when(appointmentRepository.count()).thenReturn(12L);
        when(insuranceRepository.count()).thenReturn(5L);

        when(userRepository.countUsersByRole()).thenReturn(List.of(
                new Object[]{"ADMIN", 1L},
                new Object[]{"DOCTOR", 2L},
                new Object[]{"PATIENT", 3L}
        ));
        when(patientRepository.countPatientsByBloodGroup()).thenReturn(List.of(
                new Object[]{BloodGroup.O_POSITIVE, 2L},
                new Object[]{BloodGroup.A_POSITIVE, 1L}
        ));
        when(departmentRepository.findDepartmentAppointmentCounts()).thenReturn(List.<Object[]>of(
                new Object[]{1L, "Cardiology", 2L, 7L}
        ));
        when(doctorRepository.findDoctorWorkload()).thenReturn(List.<Object[]>of(
                new Object[]{1L, "Dr. Amit Sharma", "Cardiology", 5L}
        ));

        AdminDashboardReport report = adminService.getDashboardReport();

        assertEquals(6L, report.getTotalUsers());
        assertEquals(5L, report.getActiveUsers());
        assertEquals(1L, report.getDisabledUsers());
        assertEquals(5L, report.getTotalPatients());
        assertEquals(5L, report.getTotalDoctors());
        assertEquals(5L, report.getTotalDepartments());
        assertEquals(12L, report.getTotalAppointments());
        assertEquals(5L, report.getTotalInsurancePolicies());
        assertEquals(3L, report.getUsersByRole().get("PATIENT"));
        assertEquals(2L, report.getPatientsByBloodGroup().get("O_POSITIVE"));
        assertEquals(1, report.getAppointmentsByDepartment().size());
        assertEquals("Cardiology", report.getAppointmentsByDepartment().get(0).getDepartmentName());
        assertEquals(7L, report.getAppointmentsByDepartment().get(0).getAppointmentCount());
        assertEquals(1, report.getDoctorWorkload().size());
        assertEquals("Dr. Amit Sharma", report.getDoctorWorkload().get(0).getDoctorName());
        assertEquals(5L, report.getDoctorWorkload().get(0).getAppointmentCount());
    }
}
