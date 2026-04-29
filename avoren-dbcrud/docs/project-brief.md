# Project Brief

## Working name
Role-Based CRUD Platform

## Summary
This project is a Spring Boot-based enterprise platform for building metadata-driven maintenance editors over multiple disparate databases. It is intended to reduce the cost and inconsistency of creating internal CRUD and maintenance tools across legacy and modern systems while preserving strong control over permissions, auditing, and bulk operations.

## Problem
In many enterprise environments, internal editors are built repeatedly and inconsistently:

- each maintenance tool is custom-built
- security rules vary wildly
- audit logging is incomplete or absent
- bulk update safety is inconsistent
- database-specific quirks leak into every implementation
- relationships across systems are difficult to model and maintain

Teams end up with fragile tools, duplicated effort, and dangerous manual processes.

## Proposed solution
Build a platform that uses metadata to define editors, relationships, permissions, layouts, and execution behavior. Each editor starts from a common base model and can be customized through per-editor profile configuration.

The system should support:
- multiple database connectors
- configurable editor definitions
- role-aware UI and API behavior
- field- and action-level access control
- audit logging
- controlled mass-update jobs
- future AI-assisted builder workflows

## Primary users
- internal application support teams
- operations users
- business analysts with elevated maintenance access
- administrators managing editor definitions and permissions
- developers configuring connectors, metadata, and custom workflows

## Product principles
- safety over magic
- metadata-driven, not hardcoded
- honest about database-specific behavior
- strong auditability
- controlled extensibility
- AI assists humans; it does not silently act on production data

## Success criteria
- new editors can be created much faster than custom-coded tools
- permissions are centralized and consistent
- change history is complete and reviewable
- bulk updates are previewable, controllable, and auditable
- multiple backends can be supported without forking the whole product model
