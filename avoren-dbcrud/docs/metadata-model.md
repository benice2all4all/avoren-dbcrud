# Metadata Model

## Core entities

### `system`
Represents a target enterprise system or logical source.

Fields may include:
- `id`
- `name`
- `type` (sqlserver, db2i, db2luw, etc.)
- `description`
- `connectionRef`
- `enabled`

### `connection_ref`
Reference to a secret-backed connection definition.

Fields may include:
- `id`
- `name`
- `secretKey`
- `environment`
- `driverType`
- `capabilities`

### `editor_definition`
Defines the base editor.

Fields may include:
- `id`
- `name`
- `systemId`
- `baseObject`
- `objectType` (table/view/custom query)
- `primaryKeyDefinition`
- `defaultSort`
- `defaultFilters`
- `allowCreate`
- `allowUpdate`
- `allowDelete`
- `allowBulkUpdate`
- `auditPolicy`
- `transactionPolicy`

### `field_definition`
Defines a field in the editor.

Fields may include:
- `id`
- `editorId`
- `name`
- `label`
- `sourceExpression`
- `dataType`
- `nullable`
- `editable`
- `required`
- `searchable`
- `sortable`
- `widgetType`
- `validationRules`

### `relationship_definition`
Defines how the editor links to other records/editors.

Fields may include:
- `id`
- `editorId`
- `name`
- `targetEditorId`
- `relationshipType`
- `joinDefinition`
- `displayMode`
- `allowNavigation`

### `editor_profile`
Overrides and customizes a base editor for a specific page/profile use.

Fields may include:
- `id`
- `editorId`
- `name`
- `layoutConfig`
- `fieldOverrides`
- `actionOverrides`
- `warnings`
- `defaultTabs`
- `relatedPanels`

### `role_definition`
Represents an internal role.

Fields may include:
- `id`
- `name`
- `description`
- `sourceType` (local, ldap-mapped)

### `permission_rule`
Defines permissions at editor/field/action level.

Fields may include:
- `id`
- `roleId`
- `targetType`
- `targetId`
- `permissionType`
- `effect`
- `conditionExpression`

### `batch_job_definition`
Defines a mass update or repeatable controlled operation.

Fields may include:
- `id`
- `editorId`
- `name`
- `operationType`
- `selectionLogic`
- `updateSpec`
- `approvalRequired`
- `chunkSize`
- `safetyThresholds`

### `audit_event`
Tracks operational and change events.

Fields may include:
- `id`
- `eventType`
- `actor`
- `timestamp`
- `editorId`
- `recordKey`
- `beforeJson`
- `afterJson`
- `jobId`
- `reason`

## Modeling principle
The metadata model should be expressive enough to generate useful editors and workflows, but constrained enough that behavior remains reviewable, auditable, and safe.
