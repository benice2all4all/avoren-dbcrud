package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.ProfileDefinitionEntity;

public interface ProfileDefinitionRepository extends JpaRepository<ProfileDefinitionEntity, String> {
}
