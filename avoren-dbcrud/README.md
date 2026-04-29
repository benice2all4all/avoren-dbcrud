# Role-Based CRUD Platform

A Maven-based Spring Boot project for building metadata-driven CRUD editors across multiple enterprise databases, with RBAC, Active Directory integration, auditing, controlled mass updates, and future AI-assisted builder workflows.

## Current project status

This repository is now scaffolded as a real Spring Boot application so it can be cloned and opened directly in Eclipse as a Maven project.

## Tech stack

- Java 17
- Maven
- Spring Boot 3
- Spring Web
- Spring Security
- Spring Batch
- JUnit 5 / Spring Boot Test

## Initial package structure

- `com.avoren`
- `config` — Spring configuration
- `api` — starter REST endpoints
- `connectors` — database connector interfaces and placeholders
- `metadata` — metadata/config domain objects
- `crud` — CRUD engine area (to be implemented)
- `security` — auth/RBAC area (to be expanded)
- `audit` — audit model/services (to be expanded)
- `batch` — mass update orchestration (to be expanded)

## Included right now

- Maven `pom.xml`
- Spring Boot application entry point
- basic security config
- starter health endpoint
- connector foundation for:
  - SQL Server with JDBC-backed runtime mutation execution
  - Db2 LUW placeholder connector metadata
  - Db2 for i placeholder connector metadata
- metadata model classes for systems, connections, editors, fields, relationships, roles, permissions, profiles, and batch jobs
- schema inventory foundation for servers, databases, schemas, tables/views, and columns
- DDL import foundation with import job tracking
- SQL Server DDL parser contract and first metadata parser implementation
- editor recommendation service that infers UI field controls from parsed column metadata
- relationship inference and storage foundation for many-to-one style object links
- identity admin foundation for directory users and AD-group-to-role mapping
- editor registry foundation with structured editor keys and catalog entries
- profile generation and profile registry foundation for editor variants
- generator definition, registry, and execution-plan preview foundation
- runtime CRUD mutation guard + connector-aware execution layer with SQL preview fallback and SQL Server-first JDBC mutation execution
- connector-backed readback for create/update flows plus sampled post-mutation readback for verified bulk updates
- lightweight static admin shell at `/admin/index.html` for platform health, metadata + identity browsing, editable metadata/identity admin flows, a mutation execution workbench, and audit drill-in flows on the seeded demo path
- persistence foundation with Spring Data JPA, H2, Flyway, and registry entities/repositories
- JUnit-backed context load test
- Eclipse-friendly `.gitignore`

## Run locally

```bash
mvn spring-boot:run
```

Then open `http://localhost:8080/` and sign in with HTTP Basic auth:

- username: `admin`
- password: `change-me`

The app now bootstraps a demo-ready local directory/admin path on startup so that the built-in `admin` user lands with effective `platform-admin` access and the admin shell loads with seeded metadata, identity, registry, and runtime demo content.

## Run tests

```bash
mvn test
```

## Open in Eclipse

- Clone the repo/project
- In Eclipse: **File → Import → Existing Maven Projects**
- Select the project folder
- Let Eclipse resolve dependencies

## Demo bootstrap highlights

Out of the box startup now seeds:

- a local `admin` directory identity with `platform-admin` and `customer-admin`
- demo AD-style groups and group-to-role mappings
- a seeded ERP demo system, connection, server, database, schema, and three data objects
- a live `editor:customer` runtime editor plus `profile:customer:operations`
- editor/profile registry entries and a sample batch job so the admin shell looks populated immediately

## Notes

This is still a foundation project, not a production CRUD platform yet. The goal here is to keep the structure real enough that the platform can be cloned, run, and meaningfully demonstrated while deeper metadata, connector behavior, RBAC, audit, and mass-update workflows continue to mature.
