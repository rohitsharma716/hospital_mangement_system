package com.rohit.hospitalMangement.repository;

import com.rohit.hospitalMangement.Entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findByActorUsernameIgnoreCase(String actorUsername, Pageable pageable);

    Page<AuditLog> findByActionIgnoreCase(String action, Pageable pageable);

    Page<AuditLog> findByActorUsernameIgnoreCaseAndActionIgnoreCase(
            String actorUsername,
            String action,
            Pageable pageable
    );
}
