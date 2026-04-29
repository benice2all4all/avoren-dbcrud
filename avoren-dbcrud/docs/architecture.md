# Architecture Overview

## High-level architecture

The platform should be designed as a metadata-driven system with a Spring Boot backend and a React frontend.

### Layers
1. Connector layer
2. Metadata/configuration layer
3. CRUD execution engine
4. Security and permission layer
5. Batch/mass-update engine
6. Audit/logging layer
7. API layer
8. UI runtime layer
9. AI-assist layer (later phase)

## Backend modules

### `platform-core`
Shared domain model, common interfaces, validation primitives, and shared utilities.

### `platform-connectors`
Connector interfaces plus implementations for:
- SQL Server
- Db2 for i
- Db2 LUW

Responsibilities:
- connection management
- schema introspection
- type mapping
- query execution
- backend capability reporting
- transaction support reporting

### `platform-metadata`
Stores and manages:
- systems
- connection references
- schemas
- editor definitions
- field definitions
- relationship definitions
- editor profiles
- permission rules
- validation metadata

### `platform-security`
Handles:
- authentication
- AD/LDAP integration
- internal role mapping
- editor/action/field permission evaluation
- session/user context

### `platform-crud-engine`
Executes metadata-driven behavior:
- list/detail/query generation
- create/update/delete operations
- field validation
- relationship navigation
- profile-driven rendering hints for UI

### `platform-batch`
Handles:
- mass update planning
- preview/dry-run
- chunked execution
- progress tracking
- failure handling
- transactional boundaries per target system

### `platform-audit`
Captures:
- who changed what
- before/after values
- timestamps
- job IDs
- editor context
- reason/approval metadata

### `platform-api`
REST endpoints for:
- editor runtime
- metadata administration
- permissions
- audit lookup
- batch job control
- health/status

### `platform-ai-assist` (future)
Supports:
- editor config generation
- schema explanation
- relationship suggestion
- query/script draft generation
- prompt/CLI-assisted builder workflows

## Frontend responsibilities

The frontend should be metadata-driven and render:
- list pages
- search/filter panels
- detail pages
- edit forms
- related record panels
- profile-aware layouts
- bulk update preview flows
- audit history views
- admin/config pages

## Important design rules

### Do not overpromise cross-database transactions
Cross-system atomicity should not be assumed. The platform should be explicit about per-system transaction behavior and use compensating/retry strategies where needed.

### Do not hide backend-specific quirks completely
Use a normalized model where possible, but preserve backend capability differences where they matter.

### Avoid ORM-heavy assumptions for dynamic metadata-driven CRUD
Use Spring Boot for structure and security, but lean on controlled JDBC or jOOQ for dynamic query generation and backend-specific behavior.
