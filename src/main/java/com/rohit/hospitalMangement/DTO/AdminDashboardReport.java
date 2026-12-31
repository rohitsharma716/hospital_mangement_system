package com.rohit.hospitalMangement.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardReport {

    private long totalUsers;
    private long activeUsers;
    private long disabledUsers;
    private long totalPatients;
    private long totalDoctors;
    private long totalDepartments;
    private long totalAppointments;
    private long totalInsurancePolicies;

    private Map<String, Long> usersByRole;
    private Map<String, Long> patientsByBloodGroup;
    private List<DepartmentAppointmentSummary> appointmentsByDepartment;
    private List<DoctorWorkloadSummary> doctorWorkload;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DepartmentAppointmentSummary {
        private Long departmentId;
        private String departmentName;
        private long doctorCount;
        private long appointmentCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DoctorWorkloadSummary {
        private Long doctorId;
        private String doctorName;
        private String specialization;
        private long appointmentCount;
    }
}
