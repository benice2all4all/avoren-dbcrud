package com.avoren.profile.service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import com.avoren.metadata.ProfileRegistryEntry;
import com.avoren.persistence.RegistryPersistenceMapper;
import com.avoren.persistence.repository.ProfileRegistryEntryRepository;

@Service
public class ProfileRegistryService {

    private final Map<String, ProfileRegistryEntry> inMemoryEntries = new ConcurrentHashMap<>();
    private final ProfileRegistryEntryRepository repository;
    private final RegistryPersistenceMapper mapper;

    public ProfileRegistryService(
        ObjectProvider<ProfileRegistryEntryRepository> repositoryProvider,
        RegistryPersistenceMapper mapper
    ) {
        this.repository = repositoryProvider.getIfAvailable();
        this.mapper = mapper;
    }

    public List<ProfileRegistryEntry> entries() {
        if (repository != null) {
            return repository.findAll().stream()
                .map(mapper::toModel)
                .toList();
        }
        return List.copyOf(inMemoryEntries.values());
    }

    public ProfileRegistryEntry save(ProfileRegistryEntry entry) {
        if (repository != null) {
            return mapper.toModel(repository.save(mapper.toEntity(entry)));
        }
        inMemoryEntries.put(entry.id(), entry);
        return entry;
    }
}
