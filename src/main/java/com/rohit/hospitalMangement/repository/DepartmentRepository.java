package com.rohit.hospitalMangement.repository;

import com.rohit.hospitalMangement.Entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    @Query("SELECT dept.id, dept.name, COUNT(DISTINCT d.id), COUNT(DISTINCT a.id) " +
           "FROM Department dept LEFT JOIN dept.doctors d LEFT JOIN d.appointments a " +
           "GROUP BY dept.id, dept.name " +
           "ORDER BY dept.name ASC")
    List<Object[]> findDepartmentAppointmentCounts();
}