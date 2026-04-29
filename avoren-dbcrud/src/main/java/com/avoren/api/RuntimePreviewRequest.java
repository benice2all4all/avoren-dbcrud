package com.avoren.api;

import com.avoren.crud.CrudMutationGuardRequest;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;

public record RuntimePreviewRequest(
    EditorDefinition editor,
    EditorProfile profile,
    CrudMutationGuardRequest guardRequest
) {
}
