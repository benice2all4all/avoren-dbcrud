package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.RuntimeMutationAuditEntity;

public interface RuntimeMutationAuditRepository extends JpaRepository<RuntimeMutationAuditEntity, Long> {
}
