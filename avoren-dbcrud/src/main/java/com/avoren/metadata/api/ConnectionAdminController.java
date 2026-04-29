package com.avoren.metadata.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.service.ConnectionAdminService;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.security.AuthorizationService;

@RestController
@RequestMapping("/api/admin/connections")
@PreAuthorize("@authorizationService.canAccessConnectionsAdmin(authentication)")
public class ConnectionAdminController {

    private final ConnectionAdminService connectionAdminService;
    private final MetadataCatalogService metadataCatalogService;
    private final AuthorizationService authorizationService;

    public ConnectionAdminController(
        ConnectionAdminService connectionAdminService,
        MetadataCatalogService metadataCatalogService,
        AuthorizationService authorizationService
    ) {
        this.connectionAdminService = connectionAdminService;
        this.metadataCatalogService = metadataCatalogService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public ConnectionPageData pageData(Authentication authentication) {
        return new ConnectionPageData(
            authorizationService.canManageConnections(authentication),
            connectionAdminService.drivers(),
            metadataCatalogService.connections()
        );
    }

    @GetMapping("/{connectionId}")
    public ConnectionReference connection(@PathVariable String connectionId) {
        return connectionAdminService.findConnection(connectionId);
    }

    @PostMapping("/test")
    public ConnectionTestResult test(@RequestBody ConnectionTestRequest request) {
        return connectionAdminService.test(request);
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageConnections(authentication)")
    @ResponseStatus(HttpStatus.CREATED)
    public ConnectionReference create(@RequestBody ConnectionTestRequest request) {
        return connectionAdminService.create(request);
    }

    @PutMapping("/{connectionId}")
    @PreAuthorize("@authorizationService.canManageConnections(authentication)")
    public ConnectionReference update(@PathVariable String connectionId, @RequestBody ConnectionTestRequest request) {
        return connectionAdminService.update(connectionId, request);
    }
}
