package com.avoren.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "profile_registry_entries")
public class ProfileRegistryEntryEntity {

    @Id
    private String id;

    @Column(nullable = false, unique = true)
    private String profileKey;

    @Column(nullable = false)
    private String editorId;

    @Column(nullable = false)
    private String profileName;

    @Column(nullable = false)
    private String title;

    private String owner;
    private String status;
    private String tags;

    @Column(length = 2000)
    private String description;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getProfileKey() { return profileKey; }
    public void setProfileKey(String profileKey) { this.profileKey = profileKey; }
    public String getEditorId() { return editorId; }
    public void setEditorId(String editorId) { this.editorId = editorId; }
    public String getProfileName() { return profileName; }
    public void setProfileName(String profileName) { this.profileName = profileName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
