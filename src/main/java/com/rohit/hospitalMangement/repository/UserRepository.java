package com.rohit.hospitalMangement.repository;

import java.util.List;
import java.util.Optional;

import com.rohit.hospitalMangement.Entity.type.ProviderType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.rohit.hospitalMangement.Entity.Users;

@Repository
public interface UserRepository extends JpaRepository<Users, Long> {

    Optional<Users> findByUsername(String username);

    boolean existsByUsername(String username);

    Optional<Users> findByProviderIdAndProviderType(String providerId, ProviderType providerType);

    List<Users> findByRoleIgnoreCase(String role);

    List<Users> findByEnabled(boolean enabled);

    List<Users> findByRoleIgnoreCaseAndEnabled(String role, boolean enabled);

    long countByEnabled(boolean enabled);

    @Query("SELECT UPPER(u.role), COUNT(u) FROM Users u GROUP BY UPPER(u.role)")
    List<Object[]> countUsersByRole();
}
