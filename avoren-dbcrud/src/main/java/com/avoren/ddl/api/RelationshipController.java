package com.avoren.ddl.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.metadata.ObjectRelationshipDefinition;
import com.avoren.relationship.service.RelationshipService;

@RestController
@RequestMapping("/api/admin/schema/relationships")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class RelationshipController {

    private final RelationshipService relationshipService;

    public RelationshipController(RelationshipService relationshipService) {
        this.relationshipService = relationshipService;
    }

    @GetMapping("/inferred")
    public List<ObjectRelationshipDefinition> inferredRelationships() {
        return relationshipService.inferredRelationships();
    }

    @GetMapping
    public List<ObjectRelationshipDefinition> storedRelationships() {
        return relationshipService.storedRelationships();
    }

    @GetMapping("/{relationshipId}")
    public ObjectRelationshipDefinition storedRelationship(@PathVariable String relationshipId) {
        return relationshipService.findStoredRelationship(relationshipId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectRelationshipDefinition createRelationship(@RequestBody ObjectRelationshipDefinition definition) {
        return relationshipService.saveRelationship(definition);
    }

    @PutMapping("/{relationshipId}")
    public ObjectRelationshipDefinition updateRelationship(@PathVariable String relationshipId,
                                                           @RequestBody ObjectRelationshipDefinition definition) {
        return relationshipService.saveRelationship(new ObjectRelationshipDefinition(
            relationshipId,
            definition.sourceObjectId(),
            definition.sourceColumn(),
            definition.targetObjectId(),
            definition.targetColumn(),
            definition.relationshipType(),
            definition.inferred(),
            definition.expression(),
            definition.notes(),
            definition.enabled()
        ));
    }
}
