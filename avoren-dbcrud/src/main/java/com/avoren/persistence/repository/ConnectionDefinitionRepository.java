package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.ConnectionDefinitionEntity;

public interface ConnectionDefinitionRepository extends JpaRepository<ConnectionDefinitionEntity, String> {
}
