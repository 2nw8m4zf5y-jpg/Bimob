# NAS project file mapping

Status: implementation contract for the owner-directed NAS extension change.

## Scope

NAGAPLAS remains the application and brand name. NAS is the project file format name and uses the `.nas` extension; it is unrelated to Network Attached Storage.

New NAS files use the existing Core `ProjectRepository`, `BimobArchiveWriter`, and `BimobArchiveReader`. This deliberately reuses the established archive and integrity contract instead of introducing a second project store or a new geometry schema.

## Container

A `.nas` file is the existing ZIP-based BIMOB archive container written by `BimobArchiveWriter`, with the extension changed to `.nas`. Its current entries are:

- `manifest.json`
- `model/model.json` (canonical Project model, schemaVersion 1)
- `integrity/sha256.json`
- reserved `chunks/` directory

The manifest carries the project identity and model entry digest. The archive reader verifies the manifest, integrity index, and canonical model. No launcher-owned geometry copy is created.

Native Core canonical JSON is decoded into the existing Core `Project` model for repository save, and the repository-loaded model is encoded back to canonical JSON when opening a project in Native Core. The model's `projectId` and `name` remain authoritative.

## Identity and storage

- A project is addressed by its canonical `projectId`, never by its display name.
- The private filename is SHA-256(projectId UTF-8) followed by `.nas`.
- The SharedPreferences index key is `project::<projectId>`; it is a rebuildable listing cache, not project data.
- Native Core initializes project identity before the first level/edit command. Identity is not an Undo/Redo operation.
- Saving an existing ID atomically replaces that project's archive and verifies byte read-back and repository model read-back.
- Listing scans `.nas` files through `ProjectRepository.load`, allowing recovery of an archive whose index update was interrupted.
- Equal display names are allowed because file and index identity are projectId-based.
- A file is accepted only when the archive validates, projectId/name are nonblank, at least one level exists, and the filename matches projectId.
- Corrupt or mismatched files are retained and reported; they are not silently overwritten or deleted.

## Legacy compatibility

The previous app path stored canonical JSON in name-hashed `.nagaplas` files with a name-keyed SharedPreferences marker. On first listing, a valid legacy file is decoded, its legacy display name is restored from the old index, and the existing `ProjectRepository` writes a `.nas` archive to the projectId-derived path. The archive is loaded back and identity-checked before the index marker is migrated. The original legacy file is retained as a recovery copy.

Legacy projects that reused the old fixed native ID are assigned a deterministic migration ID derived from the legacy name and file content when a collision is detected, so records do not overwrite one another. If archive creation succeeds but the index commit fails, the next listing recovers the archive from disk and retries the index migration.

This format reuses the already implemented archive/container and repository contracts. Any future schema change still requires explicit versioning, migration, integrity checks, and recovery tests.
