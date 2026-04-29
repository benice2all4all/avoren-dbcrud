package com.avoren.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.avoren.editor.service.EditorRegistryService;
import com.avoren.generator.service.GeneratorService;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.EditorRegistryEntry;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.GeneratorDefinition;
import com.avoren.metadata.GeneratorInputDefinition;
import com.avoren.metadata.ProfileRegistryEntry;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.EditorStatus;
import com.avoren.metadata.enums.GeneratorMode;
import com.avoren.metadata.enums.GeneratorStatus;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.ProfileStatus;
import com.avoren.metadata.enums.WidgetType;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.persistence.repository.EditorDefinitionRepository;
import com.avoren.persistence.repository.EditorRegistryEntryRepository;
import com.avoren.persistence.repository.GeneratorDefinitionRepository;
import com.avoren.persistence.repository.GeneratorRegistryEntryRepository;
import com.avoren.persistence.repository.ProfileDefinitionRepository;
import com.avoren.persistence.repository.ProfileRegistryEntryRepository;
import com.avoren.profile.service.ProfileRegistryService;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:registry-service-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=true"
})
class RegistryServicePersistenceIntegrationTests {

    @Autowired
    private EditorRegistryService editorRegistryService;

    @Autowired
    private ProfileRegistryService profileRegistryService;

    @Autowired
    private GeneratorService generatorService;

    @Autowired
    private MetadataCatalogService metadataCatalogService;

    @Autowired
    private EditorRegistryEntryRepository editorRegistryEntryRepository;

    @Autowired
    private ProfileRegistryEntryRepository profileRegistryEntryRepository;

    @Autowired
    private GeneratorRegistryEntryRepository generatorRegistryEntryRepository;

    @Autowired
    private EditorDefinitionRepository editorDefinitionRepository;

    @Autowired
    private ProfileDefinitionRepository profileDefinitionRepository;

    @Autowired
    private GeneratorDefinitionRepository generatorDefinitionRepository;

    @Test
    void registryAndDefinitionServicesPersistThroughJpaRepositories() {
        EditorDefinition editorDefinition = metadataCatalogService.saveEditor(new EditorDefinition(
            "editor-001",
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
        ));

        EditorRegistryEntry savedEditorRegistry = editorRegistryService.save(new EditorRegistryEntry(
            "editor-001",
            "erp.dbo.customer.maintenance",
            "Customer Maintenance",
            "erp.dbo",
            "erp.dbo",
            "customer",
            "maintenance",
            "system",
            EditorStatus.ACTIVE,
            List.of("generated", "default"),
            "Persisted editor registry entry"
        ));

        EditorProfile profileDefinition = metadataCatalogService.saveProfile(new EditorProfile(
            "profile-001",
            "editor-001",
            "default-maintenance",
            "Customer Maintenance Profile",
            "Persisted profile definition",
            Map.of("layoutType", "two-column", "showAuditPanel", true),
            Map.of("defaultVisibleFields", List.of("customer_id")),
            Map.of("showDelete", false),
            List.of("Read-only primary key"),
            List.of("details", "audit"),
            List.of("related-records")
        ));

        ProfileRegistryEntry savedProfileRegistry = profileRegistryService.save(new ProfileRegistryEntry(
            "profile-001",
            "editor.ddl-run-001.dbo.customer.default-maintenance",
            "editor-001",
            "default-maintenance",
            "Customer Maintenance Profile",
            "system",
            ProfileStatus.ACTIVE,
            List.of("generated", "default"),
            "Persisted profile registry entry"
        ));

        GeneratorDefinition definition = new GeneratorDefinition(
            "generator-001",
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

        GeneratorDefinition savedGenerator = generatorService.saveGenerator(definition);

        assertThat(savedEditorRegistry.editorKey()).isEqualTo("erp.dbo.customer.maintenance");
        assertThat(savedProfileRegistry.profileKey()).isEqualTo("editor.ddl-run-001.dbo.customer.default-maintenance");
        assertThat(savedGenerator.id()).isEqualTo("generator-001");

        assertThat(editorRegistryEntryRepository.findById("editor-001")).isPresent();
        assertThat(profileRegistryEntryRepository.findById("profile-001")).isPresent();
        assertThat(generatorRegistryEntryRepository.findById("generator-001")).isPresent();

        assertThat(editorDefinitionRepository.findById("editor-001")).isPresent();
        assertThat(profileDefinitionRepository.findById("profile-001")).isPresent();
        assertThat(generatorDefinitionRepository.findById("generator-001")).isPresent();

        assertThat(metadataCatalogService.editors())
            .contains(editorDefinition);

        assertThat(metadataCatalogService.profiles())
            .contains(profileDefinition);

        assertThat(generatorService.generators())
            .contains(definition);

        assertThat(generatorService.plan("generator-001", Map.of("customerId", "C777")))
            .extracting(plan -> plan.previewText())
            .isEqualTo("insert into customer (customer_id) values ('C777')");

        assertThat(editorRegistryService.entries())
            .extracting(EditorRegistryEntry::id)
            .contains("editor-001");

        assertThat(profileRegistryService.entries())
            .extracting(ProfileRegistryEntry::id)
            .contains("profile-001");

        assertThat(generatorService.registry())
            .extracting(entry -> entry.status())
            .contains(GeneratorStatus.ACTIVE);
    }
}
