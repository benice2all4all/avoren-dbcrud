package com.avoren.editor.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.editor.service.EditorRegistryService;
import com.avoren.metadata.EditorRegistryEntry;

@RestController
@RequestMapping("/api/admin/editors/registry")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class EditorRegistryController {

    private final EditorRegistryService editorRegistryService;

    public EditorRegistryController(EditorRegistryService editorRegistryService) {
        this.editorRegistryService = editorRegistryService;
    }

    @GetMapping
    public List<EditorRegistryEntry> entries() {
        return editorRegistryService.entries();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EditorRegistryEntry create(@RequestBody EditorRegistryEntry entry) {
        return editorRegistryService.save(entry);
    }
}
