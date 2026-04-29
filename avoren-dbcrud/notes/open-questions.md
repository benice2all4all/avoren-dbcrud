# Open Questions

## Connector decisions
- Which Db2 connector should come first: Db2 for i or Db2 LUW?
- What backend capabilities must be explicitly surfaced to the editor runtime?
- How much schema introspection should be automatic vs manually configured?

## Security decisions
- How tightly should AD groups map to internal roles?
- Do we need row-level restrictions in V1 or can that wait?
- What approval model should be required for bulk updates?

## Metadata decisions
- How flexible should relationship definitions be across systems?
- How much custom SQL should be allowed in editor definitions?
- How much profile inheritance/override complexity is acceptable?

## Batch/update decisions
- What counts as a “mass update” threshold?
- Should large jobs always require chunking?
- What rollback guarantees can realistically be offered per backend?

## Secrets/config decisions
- Where should connection secrets live in dev, test, and prod?
- Do we want encrypted app-managed secrets or external secret management from day one?

## AI-assist decisions
- What should AI be allowed to generate in V1 vs later?
- Should AI outputs always produce reviewable config or scripts instead of direct actions?
- What is the CLI/messaging developer workflow we want to support?
