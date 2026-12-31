package com.rohit.hospitalMangement.repository;

import com.rohit.hospitalMangement.Entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    @Query("SELECT d.id, d.name, d.specilization, COUNT(a) " +
           "FROM Doctor d LEFT JOIN d.appointments a " +
           "GROUP BY d.id, d.name, d.specilization " +
           "ORDER BY COUNT(a) DESC, d.name ASC")
    List<Object[]> findDoctorWorkload();
}
