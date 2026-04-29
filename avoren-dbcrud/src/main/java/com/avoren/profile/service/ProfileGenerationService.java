package com.avoren.profile.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.ProfileRegistryEntry;
import com.avoren.metadata.enums.ProfileStatus;
import com.avoren.metadata.service.MetadataCatalogService;

@Service
public class ProfileGenerationService {

    private final MetadataCatalogService metadataCatalogService;
    private final ProfileRegistryService profileRegistryService;

    public ProfileGenerationService(MetadataCatalogService metadataCatalogService, ProfileRegistryService profileRegistryService) {
        this.metadataCatalogService = metadataCatalogService;
        this.profileRegistryService = profileRegistryService;
    }

    public EditorProfile recommendProfile(String editorId) {
        EditorDefinition editor = metadataCatalogService.editors().stream()
            .filter(candidate -> candidate.id().equals(editorId))
            .findFirst()
            .orElse(null);

        if (editor == null) {
            return null;
        }

        return new EditorProfile(
            "profile:" + editorId + ":default",
            editorId,
            "default-maintenance",
            editor.name() + " Maintenance",
            "Default profile generated from editor metadata",
            Map.of(
                "layoutType", "two-column",
                "showAuditPanel", true,
                "showRelationshipsPanel", true
            ),
            Map.of(
                "defaultVisibleFields", editor.fields().stream().map(field -> field.name()).toList()
            ),
            Map.of(
                "showBulkUpdate", editor.allowBulkUpdate(),
                "showDelete", editor.allowDelete()
            ),
            List.of(),
            List.of("details", "relationships", "audit"),
            List.of("related-records", "change-history")
        );
    }

    public EditorProfile acceptRecommendedProfile(String editorId) {
        EditorProfile profile = recommendProfile(editorId);
        if (profile == null) {
            return null;
        }

        EditorProfile saved = metadataCatalogService.saveProfile(profile);
        profileRegistryService.save(new ProfileRegistryEntry(
            saved.id(),
            buildProfileKey(saved),
            saved.editorId(),
            saved.profileName(),
            saved.title(),
            "system",
            ProfileStatus.ACTIVE,
            List.of("generated", "default"),
            saved.description()
        ));
        return saved;
    }

    private String buildProfileKey(EditorProfile profile) {
        return (profile.editorId().replace(':', '.') + "." + profile.profileName()).toLowerCase();
    }
}
