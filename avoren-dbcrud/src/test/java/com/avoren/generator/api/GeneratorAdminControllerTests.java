package com.avoren.generator.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.batch.BatchAutoConfiguration"
})
@AutoConfigureMockMvc
class GeneratorAdminControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createGeneratorAndPreviewExecutionPlan() throws Exception {
        String generatorPayload = """
            {
              \"id\": \"gen-001\",
              \"name\": \"customer-seed\",
              \"title\": \"Customer Seed Generator\",
              \"systemId\": \"erp.dbo\",
              \"objectName\": \"customer\",
              \"mode\": \"PARAMETERIZED_SQL\",
              \"inputs\": [
                {
                  \"name\": \"customerId\",
                  \"label\": \"Customer ID\",
                  \"dataType\": \"string\",
                  \"required\": true,
                  \"defaultValue\": \"C100\",
                  \"helpText\": \"Seed customer id\"
                }
              ],
              \"template\": \"insert into customer (customer_id) values ('{{customerId}}')\",
              \"previewEnabled\": true,
              \"approvalRequired\": true,
              \"allowedRoles\": [\"generator-admin\"],
              \"options\": {},
              \"description\": \"Creates a customer seed row\"
            }
            """;

        String planPayload = """
            {
              \"customerId\": \"C777\"
            }
            """;

        mockMvc.perform(post("/api/admin/generators")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(generatorPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("gen-001"));

        mockMvc.perform(post("/api/admin/generators/gen-001/plan")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(planPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.previewText").value("insert into customer (customer_id) values ('C777')"))
            .andExpect(jsonPath("$.approvalRequired").value(true));

        mockMvc.perform(get("/api/admin/generators/registry")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].generatorKey").value("erp.dbo.customer.customer-seed"));
    }
}
