package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.EditorDefinitionEntity;

public interface EditorDefinitionRepository extends JpaRepository<EditorDefinitionEntity, String> {
}
