package com.avoren.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.GeneratorDefinition;
import com.avoren.metadata.GeneratorInputDefinition;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.GeneratorMode;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.WidgetType;
import com.avoren.persistence.entity.EditorDefinitionEntity;
import com.avoren.persistence.entity.EditorRegistryEntryEntity;
import com.avoren.persistence.entity.GeneratorDefinitionEntity;
import com.avoren.persistence.entity.ProfileDefinitionEntity;
import com.avoren.persistence.repository.EditorDefinitionRepository;
import com.avoren.persistence.repository.EditorRegistryEntryRepository;
import com.avoren.persistence.repository.GeneratorDefinitionRepository;
import com.avoren.persistence.repository.ProfileDefinitionRepository;

@DataJpaTest(properties = {
    "spring.flyway.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class RegistryPersistenceTests {

    @Autowired
    private EditorRegistryEntryRepository editorRegistryEntryRepository;

    @Autowired
    private EditorDefinitionRepository editorDefinitionRepository;

    @Autowired
    private ProfileDefinitionRepository profileDefinitionRepository;

    @Autowired
    private GeneratorDefinitionRepository generatorDefinitionRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void editorRegistryEntityCanPersist() {
        EditorRegistryEntryEntity entity = new EditorRegistryEntryEntity();
        entity.setId("editor-1");
        entity.setEditorKey("erp.dbo.customer.maintenance");
        entity.setTitle("Customer Maintenance");
        entity.setSystemId("erp.dbo");
        entity.setSchemaId("erp.dbo");
        entity.setObjectName("customer");
        entity.setPurpose("maintenance");
        entity.setOwner("system");
        entity.setStatus("ACTIVE");
        entity.setTags("generated,default");
        entity.setDescription("Smoke test persistence row");

        editorRegistryEntryRepository.save(entity);

        assertThat(editorRegistryEntryRepository.findById("editor-1"))
            .isPresent()
            .get()
            .extracting(EditorRegistryEntryEntity::getEditorKey)
            .isEqualTo("erp.dbo.customer.maintenance");
    }

    @Test
    void fullDefinitionEntitiesCanPersistAsJsonBlobs() throws Exception {
        EditorDefinition editorDefinition = new EditorDefinition(
            "editor-blob-1",
            "Customer Maintenance",
            "erp.dbo",
            "customer",
            ObjectType.TABLE,
            List.of("customer_id"),
            List.of("customer_id"),
            Map.of("region", "EMEA"),
            true,
            true,
            false,
            true,
            new AuditPolicy(true, true, true, true, false),
            "PER_OBJECT",
            List.of(new FieldDefinition(
                "field-1",
                "customer_id",
                "Customer ID",
                "customer_id",
                "varchar",
                false,
                false,
                true,
                true,
                true,
                WidgetType.READ_ONLY,
                List.of("required"),
                List.of("viewer"),
                List.of("editor")
            )),
            List.of(),
            List.of(new ActionDefinition("save", "Save", ActionType.UPDATE, false, false, List.of("editor"), Map.of("style", "primary"))),
            List.of("editor")
        );

        EditorProfile profileDefinition = new EditorProfile(
            "profile-blob-1",
            "editor-blob-1",
            "default-maintenance",
            "Customer Maintenance Profile",
            "Blob persistence smoke test",
            Map.of("layoutType", "two-column"),
            Map.of("defaultVisibleFields", List.of("customer_id")),
            Map.of("showDelete", false),
            List.of("Read-only primary key"),
            List.of("details"),
            List.of("related-records")
        );

        GeneratorDefinition generatorDefinition = new GeneratorDefinition(
            "generator-blob-1",
            "customer-seed",
            "Customer Seed Generator",
            "erp.dbo",
            "customer",
            GeneratorMode.PARAMETERIZED_SQL,
            List.of(new GeneratorInputDefinition("customerId", "Customer ID", "string", true, "C100", "Seed customer id")),
            "insert into customer (customer_id) values ('{{customerId}}')",
            true,
            true,
            List.of("generator-admin"),
            Map.of("dialect", "sqlserver"),
            "Creates a customer seed row"
        );

        EditorDefinitionEntity editorEntity = new EditorDefinitionEntity();
        editorEntity.setId(editorDefinition.id());
        editorEntity.setDefinitionJson(objectMapper.writeValueAsString(editorDefinition));
        editorDefinitionRepository.save(editorEntity);

        ProfileDefinitionEntity profileEntity = new ProfileDefinitionEntity();
        profileEntity.setId(profileDefinition.id());
        profileEntity.setDefinitionJson(objectMapper.writeValueAsString(profileDefinition));
        profileDefinitionRepository.save(profileEntity);

        GeneratorDefinitionEntity generatorEntity = new GeneratorDefinitionEntity();
        generatorEntity.setId(generatorDefinition.id());
        generatorEntity.setDefinitionJson(objectMapper.writeValueAsString(generatorDefinition));
        generatorDefinitionRepository.save(generatorEntity);

        assertThat(objectMapper.readValue(
            editorDefinitionRepository.findById("editor-blob-1").orElseThrow().getDefinitionJson(),
            EditorDefinition.class
        )).isEqualTo(editorDefinition);

        assertThat(objectMapper.readValue(
            profileDefinitionRepository.findById("profile-blob-1").orElseThrow().getDefinitionJson(),
            EditorProfile.class
        )).isEqualTo(profileDefinition);

        assertThat(objectMapper.readValue(
            generatorDefinitionRepository.findById("generator-blob-1").orElseThrow().getDefinitionJson(),
            GeneratorDefinition.class
        )).isEqualTo(generatorDefinition);
    }
}
