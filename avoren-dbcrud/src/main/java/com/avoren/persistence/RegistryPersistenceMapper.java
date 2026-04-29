package com.avoren.persistence;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Component;

import com.avoren.metadata.EditorRegistryEntry;
import com.avoren.metadata.GeneratorRegistryEntry;
import com.avoren.metadata.ProfileRegistryEntry;
import com.avoren.metadata.enums.EditorStatus;
import com.avoren.metadata.enums.GeneratorStatus;
import com.avoren.metadata.enums.ProfileStatus;
import com.avoren.persistence.entity.EditorRegistryEntryEntity;
import com.avoren.persistence.entity.GeneratorRegistryEntryEntity;
import com.avoren.persistence.entity.ProfileRegistryEntryEntity;

@Component
public class RegistryPersistenceMapper {

    public EditorRegistryEntryEntity toEntity(EditorRegistryEntry entry) {
        EditorRegistryEntryEntity entity = new EditorRegistryEntryEntity();
        entity.setId(entry.id());
        entity.setEditorKey(entry.editorKey());
        entity.setTitle(entry.title());
        entity.setSystemId(entry.systemId());
        entity.setSchemaId(entry.schemaId());
        entity.setObjectName(entry.objectName());
        entity.setPurpose(entry.purpose());
        entity.setOwner(entry.owner());
        entity.setStatus(enumName(entry.status()));
        entity.setTags(joinTags(entry.tags()));
        entity.setDescription(entry.description());
        return entity;
    }

    public EditorRegistryEntry toModel(EditorRegistryEntryEntity entity) {
        return new EditorRegistryEntry(
            entity.getId(),
            entity.getEditorKey(),
            entity.getTitle(),
            entity.getSystemId(),
            entity.getSchemaId(),
            entity.getObjectName(),
            entity.getPurpose(),
            entity.getOwner(),
            parseEditorStatus(entity.getStatus()),
            splitTags(entity.getTags()),
            entity.getDescription()
        );
    }

    public ProfileRegistryEntryEntity toEntity(ProfileRegistryEntry entry) {
        ProfileRegistryEntryEntity entity = new ProfileRegistryEntryEntity();
        entity.setId(entry.id());
        entity.setProfileKey(entry.profileKey());
        entity.setEditorId(entry.editorId());
        entity.setProfileName(entry.profileName());
        entity.setTitle(entry.title());
        entity.setOwner(entry.owner());
        entity.setStatus(enumName(entry.status()));
        entity.setTags(joinTags(entry.tags()));
        entity.setDescription(entry.description());
        return entity;
    }

    public ProfileRegistryEntry toModel(ProfileRegistryEntryEntity entity) {
        return new ProfileRegistryEntry(
            entity.getId(),
            entity.getProfileKey(),
            entity.getEditorId(),
            entity.getProfileName(),
            entity.getTitle(),
            entity.getOwner(),
            parseProfileStatus(entity.getStatus()),
            splitTags(entity.getTags()),
            entity.getDescription()
        );
    }

    public GeneratorRegistryEntryEntity toEntity(GeneratorRegistryEntry entry) {
        GeneratorRegistryEntryEntity entity = new GeneratorRegistryEntryEntity();
        entity.setId(entry.id());
        entity.setGeneratorKey(entry.generatorKey());
        entity.setTitle(entry.title());
        entity.setSystemId(entry.systemId());
        entity.setObjectName(entry.objectName());
        entity.setOwner(entry.owner());
        entity.setStatus(enumName(entry.status()));
        entity.setTags(joinTags(entry.tags()));
        entity.setDescription(entry.description());
        return entity;
    }

    public GeneratorRegistryEntry toModel(GeneratorRegistryEntryEntity entity) {
        return new GeneratorRegistryEntry(
            entity.getId(),
            entity.getGeneratorKey(),
            entity.getTitle(),
            entity.getSystemId(),
            entity.getObjectName(),
            entity.getOwner(),
            parseGeneratorStatus(entity.getStatus()),
            splitTags(entity.getTags()),
            entity.getDescription()
        );
    }

    private String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        return String.join(",", tags);
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(","))
            .map(String::trim)
            .filter(value -> !value.isEmpty())
            .toList();
    }

    private String enumName(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private EditorStatus parseEditorStatus(String value) {
        return value == null || value.isBlank() ? null : EditorStatus.valueOf(value);
    }

    private ProfileStatus parseProfileStatus(String value) {
        return value == null || value.isBlank() ? null : ProfileStatus.valueOf(value);
    }

    private GeneratorStatus parseGeneratorStatus(String value) {
        return value == null || value.isBlank() ? null : GeneratorStatus.valueOf(value);
    }
}
