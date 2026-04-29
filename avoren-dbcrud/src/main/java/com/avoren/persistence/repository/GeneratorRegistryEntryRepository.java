package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.GeneratorRegistryEntryEntity;

public interface GeneratorRegistryEntryRepository extends JpaRepository<GeneratorRegistryEntryEntity, String> {
}
