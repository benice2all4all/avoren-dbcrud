package com.avoren.bootstrap;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import com.avoren.identity.service.IdentityAdminService;
import com.avoren.security.PlatformRoleResolver;

@SpringBootTest(properties = {
    "platform.demo.bootstrap=true",
    "spring.security.user.name=admin",
    "spring.security.user.password=change-me",
    "spring.datasource.url=jdbc:h2:mem:demo-bootstrap-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
class DemoBootstrapIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IdentityAdminService identityAdminService;

    @Autowired
    private PlatformRoleResolver platformRoleResolver;

    @Test
    void seededAdminCanAccessAdminAndRuntimeSurfaces() throws Exception {
        assertThat(identityAdminService.findByUsername("admin")).isNotNull();
        assertThat(platformRoleResolver.resolveRoles(new TestingAuthenticationToken("admin", "n/a", "ROLE_USER")))
            .contains("platform-admin", "customer-admin");
        mockMvc.perform(get("/api/admin/metadata/registry-browser")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic("admin", "change-me")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.counts.systems", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.counts.dataObjects", greaterThanOrEqualTo(3)))
            .andExpect(jsonPath("$.editors[*].id", hasItem("editor:customer")));

        mockMvc.perform(get("/api/admin/identity/directory-browser")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic("admin", "change-me")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.users[*].username", hasItem("admin")))
            .andExpect(jsonPath("$.roles[*].id", hasItem("platform-admin")));

        mockMvc.perform(get("/api/runtime/editors/editor:customer")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic("admin", "change-me")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("editor:customer"));
    }
}
