package com.avoren.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "editor_registry_entries")
public class EditorRegistryEntryEntity {

    @Id
    private String id;

    @Column(nullable = false, unique = true)
    private String editorKey;

    @Column(nullable = false)
    private String title;

    private String systemId;
    private String schemaId;
    private String objectName;
    private String purpose;
    private String owner;
    private String status;
    private String tags;

    @Column(length = 2000)
    private String description;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEditorKey() { return editorKey; }
    public void setEditorKey(String editorKey) { this.editorKey = editorKey; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSystemId() { return systemId; }
    public void setSystemId(String systemId) { this.systemId = systemId; }
    public String getSchemaId() { return schemaId; }
    public void setSchemaId(String schemaId) { this.schemaId = schemaId; }
    public String getObjectName() { return objectName; }
    public void setObjectName(String objectName) { this.objectName = objectName; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
