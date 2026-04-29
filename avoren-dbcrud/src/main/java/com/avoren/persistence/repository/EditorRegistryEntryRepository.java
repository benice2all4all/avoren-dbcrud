package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.EditorRegistryEntryEntity;

public interface EditorRegistryEntryRepository extends JpaRepository<EditorRegistryEntryEntity, String> {
}
