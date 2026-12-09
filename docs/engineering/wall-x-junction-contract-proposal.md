# X-junction topology contract proposal (local X-001)

Status: **PROPOSAL ONLY / NOT NORMATIVE / IMPLEMENTATION NOT AUTHORIZED UNTIL OWNER APPROVAL**.

This proposal is scoped to the current owner-directed X-junction request. It does not assign an official Function ID and does not change the canonical roadmap or existing project schema.

## Existing limitation

The current `WallJoin` stores `wallA`, `wallB`, `endA`, `endB`, and a point. The two boolean endpoint flags can identify only endpoint-to-endpoint joins. They cannot represent a wall attachment at an interior station. A degree-four projection node with `SelfIntersection` is therefore not a valid persisted X-junction.

## Minimal backward-compatible model extension

Keep existing `WallJoin` records unchanged for endpoint joins. Add a versioned connection-anchor record to the canonical Project model:

- `WallAnchorRef`: `wallId`, `anchorKind` (`END_A`, `END_B`, `INTERIOR`), and `station` only for `INTERIOR`.
- `WallConnection`: stable `id`, `anchorA`, `anchorB`, canonical intersection point, and level identity.
- `station` is a normalized parameter in (0,1) measured along the canonical wall axis from A to B. It is not a screen coordinate or snap tolerance.
- Existing `WallJoin.endA/endB` migrate to `END_A/END_B` anchor references without changing their meaning.
- The new connection array is schema-versioned and must have an explicit v1-to-v2 migration. Do not silently reinterpret old booleans or write v2 data under schemaVersion 1.

A single interior-to-interior connection between the two crossing walls identifies one shared topological node. The topology projection splits each source wall at its station into two graph branches, producing exactly four edges incident to one node. The canonical wall entities remain intact; no duplicate or zero-length wall entities are created merely to simulate the crossing.

## Atomic command and validation

The native command must atomically create/update the connection and any required wall state. It must reject:

- different-level walls;
- station outside (0,1) for interior anchors;
- an intersection outside the approved geometric snap tolerance;
- parallel/collinear overlap presented as an X;
- duplicate connections for the same wall pair and station pair;
- non-finite or degenerate wall axes.

The resolved intersection point and station values are computed once at command acceptance and persisted. Preview, snap reticle, commit, topology projection, save/load, and Undo/Redo must consume the same resolved connection state.

## Persistence and history

`ProjectRepository` remains the only project archive repository. The canonical Project model carries the connection; the NAS/BIMOB archive stores it through the existing canonical model payload and integrity manifest. Connection creation/removal and any dependent topology mutation form one Undo/Redo transaction.

## Required independent oracles

1. Interior-interior X: one shared node, degree 4, exactly four incident branches.
2. Both walls retain stable logical IDs and are split only in the topology graph.
3. No duplicate nodes, zero-length edges, lost or extra branches.
4. Save/load round-trip preserves station, point, connection ID, and graph.
5. Undo removes the complete connection atomically; Redo restores it.
6. Re-edit after reload keeps the same shared node.
7. L endpoint join and T endpoint-interior attachment regressions pass.
8. Native/Kotlin parity and independent exact geometry oracle agree.

## Owner decision required

Approve or reject the anchor-reference schema, station definition, topology-only split rule, schema-version migration, and atomic command semantics before implementation. Until then, X-junction remains blocked and `SelfIntersection` must not be disabled.
