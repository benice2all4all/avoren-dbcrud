# V1 Scope

## Goal
Deliver a first usable internal platform version that proves the metadata-driven editor model, role enforcement, auditing, and controlled bulk updates.

## In scope

### Core platform
- Spring Boot application skeleton
- React frontend skeleton
- app metadata database
- authentication and user context
- RBAC foundation

### Security
- initial AD/LDAP integration path
- group-to-role mapping
- editor-level permissions
- action-level permissions
- field-level read/edit controls

### Connectors
- SQL Server connector
- one Db2 connector first (choose Db2 LUW or Db2 for i based on accessibility)

### Editor model
- systems / connections
- editor definitions
- field definitions
- relationship definitions
- editor profiles
- list/detail/edit runtime

### Execution
- create/read/update/delete for configured editors
- metadata-driven validation
- basic relationship navigation

### Audit
- before/after logging for changes
- actor, timestamp, editor, and target metadata
- audit query UI/API

### Mass updates
- preview impacted rows
- dry-run mode
- approval/confirmation step
- chunked execution
- per-job logging and status

### Config and secrets
- configuration for environments and systems
- secret references rather than raw secrets in normal editor metadata

## Out of scope for V1
- every database backend at once
- workflow/BPM engine behavior
- true distributed transactions across disparate systems
- full row-level policy engine
- AI-driven direct execution on live systems
- generic low-code “build anything” ambitions

## V1 success test
A team should be able to configure an editor against a supported backend, assign permissions, perform normal CRUD, run a controlled batch update, and review a complete audit trail without writing a custom internal app.
