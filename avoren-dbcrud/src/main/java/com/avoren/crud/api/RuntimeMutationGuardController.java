package com.avoren.crud.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.crud.ActionGuardRequest;
import com.avoren.crud.ActionGuardResult;
import com.avoren.crud.CrudMutationExecuteRequest;
import com.avoren.crud.CrudMutationExecutionResult;
import com.avoren.crud.CrudMutationGuardRequest;
import com.avoren.crud.CrudMutationGuardResult;
import com.avoren.crud.CrudMutationType;
import com.avoren.crud.service.RuntimeCrudExecutionService;
import com.avoren.crud.service.RuntimeMutationGuardService;

@RestController
@RequestMapping("/api/runtime/editors/{editorId}")
public class RuntimeMutationGuardController {

    private final RuntimeMutationGuardService runtimeMutationGuardService;
    private final RuntimeCrudExecutionService runtimeCrudExecutionService;

    public RuntimeMutationGuardController(
        RuntimeMutationGuardService runtimeMutationGuardService,
        RuntimeCrudExecutionService runtimeCrudExecutionService
    ) {
        this.runtimeMutationGuardService = runtimeMutationGuardService;
        this.runtimeCrudExecutionService = runtimeCrudExecutionService;
    }

    @PostMapping("/mutations/{mutationType}/guard")
    @ResponseStatus(HttpStatus.OK)
    public CrudMutationGuardResult guardMutation(
        @PathVariable String editorId,
        @PathVariable String mutationType,
        @RequestBody(required = false) CrudMutationGuardRequest request,
        Authentication authentication
    ) {
        return runtimeMutationGuardService.evaluateMutation(
            editorId,
            CrudMutationType.fromToken(mutationType),
            request,
            authentication
        );
    }

    @PostMapping("/mutations/{mutationType}/execute")
    @ResponseStatus(HttpStatus.OK)
    public CrudMutationExecutionResult executeMutation(
        @PathVariable String editorId,
        @PathVariable String mutationType,
        @RequestBody(required = false) CrudMutationExecuteRequest request,
        Authentication authentication
    ) {
        return runtimeCrudExecutionService.execute(
            editorId,
            CrudMutationType.fromToken(mutationType),
            request,
            authentication
        );
    }

    @PostMapping("/actions/{actionId}/guard")
    @ResponseStatus(HttpStatus.OK)
    public ActionGuardResult guardAction(
        @PathVariable String editorId,
        @PathVariable String actionId,
        @RequestBody(required = false) ActionGuardRequest request,
        Authentication authentication
    ) {
        return runtimeMutationGuardService.evaluateAction(editorId, actionId, request, authentication);
    }
}
