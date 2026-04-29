package com.avoren.editor.service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import com.avoren.metadata.EditorRegistryEntry;
import com.avoren.persistence.RegistryPersistenceMapper;
import com.avoren.persistence.repository.EditorRegistryEntryRepository;

@Service
public class EditorRegistryService {

    private final Map<String, EditorRegistryEntry> inMemoryEntries = new ConcurrentHashMap<>();
    private final EditorRegistryEntryRepository repository;
    private final RegistryPersistenceMapper mapper;

    public EditorRegistryService(
        ObjectProvider<EditorRegistryEntryRepository> repositoryProvider,
        RegistryPersistenceMapper mapper
    ) {
        this.repository = repositoryProvider.getIfAvailable();
        this.mapper = mapper;
    }

    public List<EditorRegistryEntry> entries() {
        if (repository != null) {
            return repository.findAll().stream()
                .map(mapper::toModel)
                .toList();
        }
        return List.copyOf(inMemoryEntries.values());
    }

    public EditorRegistryEntry save(EditorRegistryEntry entry) {
        if (repository != null) {
            return mapper.toModel(repository.save(mapper.toEntity(entry)));
        }
        inMemoryEntries.put(entry.id(), entry);
        return entry;
    }
}
