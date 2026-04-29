package com.avoren.profile.api;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.metadata.ProfileRegistryEntry;
import com.avoren.profile.service.ProfileRegistryService;

@RestController
@RequestMapping("/api/admin/profiles/registry")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class ProfileRegistryController {

    private final ProfileRegistryService profileRegistryService;

    public ProfileRegistryController(ProfileRegistryService profileRegistryService) {
        this.profileRegistryService = profileRegistryService;
    }

    @GetMapping
    public List<ProfileRegistryEntry> entries() {
        return profileRegistryService.entries();
    }
}
