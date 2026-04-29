package com.avoren.generator.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.generator.service.GeneratorService;
import com.avoren.metadata.GeneratorDefinition;
import com.avoren.metadata.GeneratorExecutionPlan;
import com.avoren.metadata.GeneratorRegistryEntry;

@RestController
@RequestMapping("/api/admin/generators")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class GeneratorAdminController {

    private final GeneratorService generatorService;

    public GeneratorAdminController(GeneratorService generatorService) {
        this.generatorService = generatorService;
    }

    @GetMapping
    public List<GeneratorDefinition> generators() {
        return generatorService.generators();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GeneratorDefinition create(@RequestBody GeneratorDefinition definition) {
        return generatorService.saveGenerator(definition);
    }

    @GetMapping("/registry")
    public List<GeneratorRegistryEntry> registry() {
        return generatorService.registry();
    }

    @PostMapping("/{generatorId}/plan")
    public GeneratorExecutionPlan plan(@PathVariable String generatorId, @RequestBody Map<String, String> inputs, Authentication authentication) {
        return generatorService.plan(generatorId, inputs, authentication);
    }
}
