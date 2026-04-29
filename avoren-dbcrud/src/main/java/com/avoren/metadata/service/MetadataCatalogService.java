package com.avoren.metadata.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.avoren.metadata.BatchJobDefinition;
import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.MetadataCatalog;
import com.avoren.metadata.RoleDefinition;
import com.avoren.metadata.SystemDefinition;
import com.avoren.persistence.entity.ConnectionDefinitionEntity;
import com.avoren.persistence.entity.EditorDefinitionEntity;
import com.avoren.persistence.entity.ProfileDefinitionEntity;
import com.avoren.persistence.repository.ConnectionDefinitionRepository;
import com.avoren.persistence.repository.EditorDefinitionRepository;
import com.avoren.persistence.repository.ProfileDefinitionRepository;

@Service
public class MetadataCatalogService {

    private final Map<String, SystemDefinition> systems = new ConcurrentHashMap<>();
    private final Map<String, ConnectionReference> connections = new ConcurrentHashMap<>();
    private final Map<String, EditorDefinition> editors = new ConcurrentHashMap<>();
    private final Map<String, EditorProfile> profiles = new ConcurrentHashMap<>();
    private final Map<String, RoleDefinition> roles = new ConcurrentHashMap<>();
    private final Map<String, BatchJobDefinition> batchJobs = new ConcurrentHashMap<>();
    private final ConnectionDefinitionRepository connectionDefinitionRepository;
    private final EditorDefinitionRepository editorDefinitionRepository;
    private final ProfileDefinitionRepository profileDefinitionRepository;
    private final ObjectMapper objectMapper;

    public MetadataCatalogService(
        ObjectProvider<ConnectionDefinitionRepository> connectionDefinitionRepositoryProvider,
        ObjectProvider<EditorDefinitionRepository> editorDefinitionRepositoryProvider,
        ObjectProvider<ProfileDefinitionRepository> profileDefinitionRepositoryProvider,
        ObjectMapper objectMapper
    ) {
        this.connectionDefinitionRepository = connectionDefinitionRepositoryProvider.getIfAvailable();
        this.editorDefinitionRepository = editorDefinitionRepositoryProvider.getIfAvailable();
        this.profileDefinitionRepository = profileDefinitionRepositoryProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    public MetadataCatalog catalog() {
        return new MetadataCatalog(
            sorted(systems),
            sorted(connections),
            editors(),
            profiles(),
            sorted(roles),
            sorted(batchJobs)
        );
    }

    public List<SystemDefinition> systems() {
        return sorted(systems);
    }

    public SystemDefinition saveSystem(SystemDefinition definition) {
        systems.put(definition.id(), definition);
        return definition;
    }

    public SystemDefinition findSystem(String systemId) {
        if (systemId == null || systemId.isBlank()) {
            return null;
        }
        return systems.get(systemId);
    }

    public List<ConnectionReference> connections() {
        if (connectionDefinitionRepository != null) {
            return connectionDefinitionRepository.findAll().stream()
                .map(entity -> fromJson(entity.getDefinitionJson(), ConnectionReference.class))
                .sorted(Comparator.comparing(ConnectionReference::id, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
        }
        return sorted(connections);
    }

    public ConnectionReference saveConnection(ConnectionReference definition) {
        if (connectionDefinitionRepository != null) {
            ConnectionDefinitionEntity entity = new ConnectionDefinitionEntity();
            entity.setId(definition.id());
            entity.setDefinitionJson(toJson(definition));
            connectionDefinitionRepository.save(entity);
            return definition;
        }
        connections.put(definition.id(), definition);
        return definition;
    }

    public ConnectionReference findConnection(String connectionId) {
        if (connectionId == null || connectionId.isBlank()) {
            return null;
        }
        if (connectionDefinitionRepository != null) {
            return connectionDefinitionRepository.findById(connectionId)
                .map(entity -> fromJson(entity.getDefinitionJson(), ConnectionReference.class))
                .orElse(null);
        }
        return connections.get(connectionId);
    }

    public List<EditorDefinition> editors() {
        if (editorDefinitionRepository != null) {
            return editorDefinitionRepository.findAll().stream()
                .map(entity -> fromJson(entity.getDefinitionJson(), EditorDefinition.class))
                .sorted(Comparator.comparing(Object::toString))
                .toList();
        }
        return sorted(editors);
    }

    public EditorDefinition saveEditor(EditorDefinition definition) {
        if (editorDefinitionRepository != null) {
            EditorDefinitionEntity entity = new EditorDefinitionEntity();
            entity.setId(definition.id());
            entity.setDefinitionJson(toJson(definition));
            editorDefinitionRepository.save(entity);
            return definition;
        }
        editors.put(definition.id(), definition);
        return definition;
    }

    public EditorDefinition findEditor(String editorId) {
        if (editorId == null || editorId.isBlank()) {
            return null;
        }
        if (editorDefinitionRepository != null) {
            return editorDefinitionRepository.findById(editorId)
                .map(entity -> fromJson(entity.getDefinitionJson(), EditorDefinition.class))
                .orElse(null);
        }
        return editors.get(editorId);
    }

    public List<EditorProfile> profiles() {
        if (profileDefinitionRepository != null) {
            return profileDefinitionRepository.findAll().stream()
                .map(entity -> fromJson(entity.getDefinitionJson(), EditorProfile.class))
                .sorted(Comparator.comparing(Object::toString))
                .toList();
        }
        return sorted(profiles);
    }

    public EditorProfile saveProfile(EditorProfile definition) {
        if (profileDefinitionRepository != null) {
            ProfileDefinitionEntity entity = new ProfileDefinitionEntity();
            entity.setId(definition.id());
            entity.setDefinitionJson(toJson(definition));
            profileDefinitionRepository.save(entity);
            return definition;
        }
        profiles.put(definition.id(), definition);
        return definition;
    }

    public EditorProfile findProfile(String profileId) {
        if (profileId == null || profileId.isBlank()) {
            return null;
        }
        if (profileDefinitionRepository != null) {
            return profileDefinitionRepository.findById(profileId)
                .map(entity -> fromJson(entity.getDefinitionJson(), EditorProfile.class))
                .orElse(null);
        }
        return profiles.get(profileId);
    }

    public List<RoleDefinition> roles() {
        return sorted(roles);
    }

    public RoleDefinition saveRole(RoleDefinition definition) {
        roles.put(definition.id(), definition);
        return definition;
    }

    public List<BatchJobDefinition> batchJobs() {
        return sorted(batchJobs);
    }

    public BatchJobDefinition saveBatchJob(BatchJobDefinition definition) {
        batchJobs.put(definition.id(), definition);
        return definition;
    }

    private <T> List<T> sorted(Map<String, T> values) {
        List<T> list = new ArrayList<>(values.values());
        list.sort(Comparator.comparing(Object::toString));
        return List.copyOf(list);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize metadata definition", exception);
        }
    }

    private <T> T fromJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize metadata definition", exception);
        }
    }
}
