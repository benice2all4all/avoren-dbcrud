package com.avoren.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "generator_definitions")
public class GeneratorDefinitionEntity {

    @Id
    private String id;

    @Lob
    @Column(nullable = false)
    private String definitionJson;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getDefinitionJson() { return definitionJson; }
    public void setDefinitionJson(String definitionJson) { this.definitionJson = definitionJson; }
}
