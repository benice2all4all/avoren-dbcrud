package com.avoren.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.avoren.persistence.entity.ProfileRegistryEntryEntity;

public interface ProfileRegistryEntryRepository extends JpaRepository<ProfileRegistryEntryEntity, String> {
}
