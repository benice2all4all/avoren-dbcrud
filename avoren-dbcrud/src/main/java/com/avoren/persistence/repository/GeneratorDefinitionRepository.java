package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.GeneratorDefinitionEntity;

public interface GeneratorDefinitionRepository extends JpaRepository<GeneratorDefinitionEntity, String> {
}
