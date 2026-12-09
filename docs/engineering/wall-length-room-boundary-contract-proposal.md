# Wall length, junction faces, and room boundary contract proposal

Status: **PROPOSAL ONLY / NOT NORMATIVE / OWNER DECISION REQUIRED**  
Local task reference: REC-1156-GEO-SEMANTICS. This is not an official Function ID.

## 1. Canonical wall length

Recommended definition: a wall's canonical length is the Euclidean distance between its Native Project axis endpoints:

`L_axis = hypot(B.x - A.x, B.y - A.y)`

The axis is the geometric source of truth. Wall thickness is an independent positive value measured perpendicular to the axis. Applying a thickness anchor offset translates both endpoints by the same normal vector and must not change `L_axis`.

A join may not shorten, extend, or move a canonical axis solely to make rendered wall faces look joined. Any user-authored endpoint edit is a separate geometry command and must have explicit semantics.

**Owner decision:** confirm whether dimension labels and the primary wall-length property display axis length, clear/visible face length, or both. Recommendation: axis length is the primary editable dimension; clear/visible length is derived and separately labelled.

## 2. Rendered wall faces

Rendered footprint is derived from canonical axis + thickness + approved junction connections. It is not a source from which the axis is reconstructed.

- Free wall: rectangular footprint around the axis.
- L-junction: resolve the two wall-face offsets with a deterministic miter; use a bounded bevel fallback for near-parallel/acute cases. Preserve both axes and lengths.
- T-junction: host wall axis and footprint remain continuous. Branch endpoint remains at the canonical host-axis attachment station; branch face is clipped/trimmed to the host face by the junction resolver. This may make the visible branch face shorter than its axis length by a thickness-dependent amount; that is derived face geometry, not lost wall length.
- X-junction: the four branches share one canonical intersection node; face union/trim is derived from the connection contract. No wall axis is shortened to hide overlap.

Miter/bevel limits, face ownership, and overlap precedence must be deterministic and tested at different thicknesses, angles, and levels.

## 3. Room boundary

Current room creation generates four wall entities; a separate persistent Room boundary source has not been established in the inspected model.

Recommended rule: a room's usable/finished boundary is a derived loop from the selected wall faces, not a replacement for the wall axes. Detaching or moving one wall removes only its relevant connection(s) and recomputes the derived loop. It must not mutate unaffected wall axes or reapply thickness offsets to them.

If a persistent Room entity/area is later introduced, its boundary definition, stable identity, and update semantics require a separate versioned contract. Do not persist a reconstructed boundary as wall axis geometry.

## 4. Move and endpoint-edit semantics

- Whole-wall MOVE: translate the selected axis rigidly; detach its joins as the current implementation does; preserve all other wall axes exactly.
- Endpoint edit at an explicit connection: move the selected endpoint and update the connection atomically. Whether adjacent walls translate, rotate, resize, or detach is a separate owner decision. Do not silently resize a neighbor.
- Undo/Redo: restore Project walls, connection records, and derived room loop as one transaction.

## 5. Required acceptance oracles

1. A 1000mm axis wall remains exactly 1000mm after free placement, T attachment, L attachment, save/load, and Undo/Redo.
2. Rendered face dimensions may differ from axis length only as a documented derived junction result; axis endpoints remain unchanged.
3. Whole-wall move in a closed rectangular room leaves all non-selected wall axes bitwise/geometrically unchanged and removes only selected-wall connections.
4. Detach/reattach and delete/restore preserve unaffected wall endpoints, thickness, and corners.
5. Room boundary is recomputed from faces and never used to overwrite canonical axes.
6. T and L remain valid; X is not accepted until its shared-node/interior-station contract is approved and implemented.
7. Native and Kotlin render data use explicit canonical axes; legacy BGR1 is decode-only compatibility.

## 6. Owner decisions required before further geometry implementation

Approve/reject:
- axis length as primary wall length vs face/clear length;
- T branch termination at host face while axis endpoint remains on host axis;
- L miter/bevel fallback and maximum miter rule;
- room boundary as derived finished-face loop vs explicit persistent Room model;
- endpoint-edit behavior for connected neighbors (preserve length by translate/rotate, resize, or detach).

Until approval, current safe implementation preserves canonical axes and whole-wall move isolation; no speculative X topology or room-area persistence is added.
