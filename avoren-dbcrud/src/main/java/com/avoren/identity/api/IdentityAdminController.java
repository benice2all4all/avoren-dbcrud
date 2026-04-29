package com.avoren.identity.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.avoren.identity.service.IdentityAdminService;
import com.avoren.metadata.AdGroupRoleMapping;
import com.avoren.metadata.DirectoryUser;
import com.avoren.metadata.IdentityAccessExplanation;
import com.avoren.metadata.IdentityDirectorySnapshot;

@RestController
@RequestMapping("/api/admin/identity")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class IdentityAdminController {

    private final IdentityAdminService identityAdminService;

    public IdentityAdminController(IdentityAdminService identityAdminService) {
        this.identityAdminService = identityAdminService;
    }

    @GetMapping("/directory-browser")
    public IdentityDirectorySnapshot directoryBrowser() {
        return identityAdminService.directorySnapshot();
    }

    @GetMapping("/users")
    public List<DirectoryUser> users() {
        return identityAdminService.users();
    }

    @GetMapping("/users/{username}/access-explanation")
    public IdentityAccessExplanation accessExplanation(@PathVariable String username) {
        IdentityAccessExplanation explanation = identityAdminService.explainAccess(username);
        if (explanation == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Directory user not found: " + username);
        }
        return explanation;
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public DirectoryUser createUser(@RequestBody DirectoryUser user) {
        return identityAdminService.saveUser(user);
    }

    @PutMapping("/users/{userId}")
    public DirectoryUser updateUser(@PathVariable String userId, @RequestBody DirectoryUser user) {
        return identityAdminService.saveUser(new DirectoryUser(
            userId,
            user.username(),
            user.displayName(),
            user.email(),
            user.adGroups(),
            user.localRoles(),
            user.enabled()
        ));
    }

    @GetMapping("/ad-group-mappings")
    public List<AdGroupRoleMapping> mappings() {
        return identityAdminService.mappings();
    }

    @PostMapping("/ad-group-mappings")
    @ResponseStatus(HttpStatus.CREATED)
    public AdGroupRoleMapping createMapping(@RequestBody AdGroupRoleMapping mapping) {
        return identityAdminService.saveMapping(mapping);
    }

    @PutMapping("/ad-group-mappings/{mappingId}")
    public AdGroupRoleMapping updateMapping(@PathVariable String mappingId, @RequestBody AdGroupRoleMapping mapping) {
        return identityAdminService.saveMapping(new AdGroupRoleMapping(
            mappingId,
            mapping.adGroup(),
            mapping.roleId(),
            mapping.enabled(),
            mapping.notes()
        ));
    }
}
