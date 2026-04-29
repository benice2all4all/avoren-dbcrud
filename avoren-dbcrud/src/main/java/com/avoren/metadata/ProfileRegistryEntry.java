package com.avoren.metadata;

import java.util.List;

import com.avoren.metadata.enums.ProfileStatus;

public record ProfileRegistryEntry(
    String id,
    String profileKey,
    String editorId,
    String profileName,
    String title,
    String owner,
    ProfileStatus status,
    List<String> tags,
    String description
) {
}
