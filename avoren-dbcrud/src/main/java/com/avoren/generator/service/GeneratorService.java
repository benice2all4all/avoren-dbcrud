package com.avoren.generator.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.avoren.metadata.GeneratorDefinition;
import com.avoren.metadata.GeneratorExecutionPlan;
import com.avoren.metadata.GeneratorInputDefinition;
import com.avoren.metadata.GeneratorRegistryEntry;
import com.avoren.security.AuthorizationService;
import com.avoren.metadata.enums.GeneratorStatus;
import com.avoren.persistence.RegistryPersistenceMapper;
import com.avoren.persistence.entity.GeneratorDefinitionEntity;
import com.avoren.persistence.repository.GeneratorDefinitionRepository;
import com.avoren.persistence.repository.GeneratorRegistryEntryRepository;

@Service
public class GeneratorService {

    private final Map<String, GeneratorDefinition> generators = new ConcurrentHashMap<>();
    private final Map<String, GeneratorRegistryEntry> inMemoryRegistry = new ConcurrentHashMap<>();
    private final GeneratorDefinitionRepository definitionRepository;
    private final GeneratorRegistryEntryRepository registryRepository;
    private final RegistryPersistenceMapper mapper;
    private final ObjectMapper objectMapper;
    private final AuthorizationService authorizationService;

    public GeneratorService(
        ObjectProvider<GeneratorDefinitionRepository> definitionRepositoryProvider,
        ObjectProvider<GeneratorRegistryEntryRepository> registryRepositoryProvider,
        RegistryPersistenceMapper mapper,
        ObjectMapper objectMapper,
        AuthorizationService authorizationService
    ) {
        this.definitionRepository = definitionRepositoryProvider.getIfAvailable();
        this.registryRepository = registryRepositoryProvider.getIfAvailable();
        this.mapper = mapper;
        this.objectMapper = objectMapper;
        this.authorizationService = authorizationService;
    }

    public List<GeneratorDefinition> generators() {
        if (definitionRepository != null) {
            return definitionRepository.findAll().stream()
                .map(entity -> fromJson(entity.getDefinitionJson()))
                .toList();
        }
        return List.copyOf(generators.values());
    }

    public GeneratorDefinition saveGenerator(GeneratorDefinition definition) {
        if (definitionRepository != null) {
            GeneratorDefinitionEntity entity = new GeneratorDefinitionEntity();
            entity.setId(definition.id());
            entity.setDefinitionJson(toJson(definition));
            definitionRepository.save(entity);
        } else {
            generators.put(definition.id(), definition);
        }

        GeneratorRegistryEntry entry = new GeneratorRegistryEntry(
            definition.id(),
            buildGeneratorKey(definition),
            definition.title(),
            definition.systemId(),
            definition.objectName(),
            "system",
            GeneratorStatus.ACTIVE,
            List.of("generator"),
            definition.description()
        );

        if (registryRepository != null) {
            registryRepository.save(mapper.toEntity(entry));
        } else {
            inMemoryRegistry.put(definition.id(), entry);
        }
        return definition;
    }

    public List<GeneratorRegistryEntry> registry() {
        if (registryRepository != null) {
            return registryRepository.findAll().stream()
                .map(mapper::toModel)
                .toList();
        }
        return List.copyOf(inMemoryRegistry.values());
    }

    public GeneratorDefinition findGenerator(String generatorId) {
        return loadGenerator(generatorId);
    }

    public GeneratorExecutionPlan plan(String generatorId, Map<String, String> providedInputs) {
        GeneratorDefinition definition = loadGenerator(generatorId);
        if (definition == null) {
            return null;
        }
        return buildPlan(generatorId, providedInputs, definition);
    }

    public GeneratorExecutionPlan plan(String generatorId, Map<String, String> providedInputs, Authentication authentication) {
        GeneratorDefinition definition = loadGenerator(generatorId);
        if (definition == null) {
            return null;
        }

        authorizationService.requireGeneratorAccess(authentication, definition);
        return buildPlan(generatorId, providedInputs, definition);
    }

    private GeneratorExecutionPlan buildPlan(String generatorId, Map<String, String> providedInputs, GeneratorDefinition definition) {
        Map<String, String> resolved = new LinkedHashMap<>();
        for (GeneratorInputDefinition input : definition.inputs()) {
            String value = providedInputs.getOrDefault(input.name(), input.defaultValue());
            resolved.put(input.name(), value);
        }

        String preview = definition.template();
        if (preview != null) {
            for (Map.Entry<String, String> entry : resolved.entrySet()) {
                preview = preview.replace("{{" + entry.getKey() + "}}", entry.getValue() == null ? "" : entry.getValue());
            }
        }

        return new GeneratorExecutionPlan(
            generatorId,
            Map.copyOf(resolved),
            preview,
            List.of(definition.objectName()),
            definition.approvalRequired(),
            true
        );
    }

    private GeneratorDefinition loadGenerator(String generatorId) {
        if (definitionRepository != null) {
            return definitionRepository.findById(generatorId)
                .map(entity -> fromJson(entity.getDefinitionJson()))
                .orElse(null);
        }
        return generators.get(generatorId);
    }

    private String buildGeneratorKey(GeneratorDefinition definition) {
        return (definition.systemId().replace(':', '.') + "." + definition.objectName() + "." + definition.name()).toLowerCase();
    }

    private String toJson(GeneratorDefinition definition) {
        try {
            return objectMapper.writeValueAsString(definition);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize generator definition", exception);
        }
    }

    private GeneratorDefinition fromJson(String json) {
        try {
            return objectMapper.readValue(json, GeneratorDefinition.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize generator definition", exception);
        }
    }
}
